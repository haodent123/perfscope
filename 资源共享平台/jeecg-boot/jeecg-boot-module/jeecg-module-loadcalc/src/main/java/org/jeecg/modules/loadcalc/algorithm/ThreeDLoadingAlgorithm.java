package org.jeecg.modules.loadcalc.algorithm;

import org.jeecg.modules.loadcalc.entity.*;
import org.jeecg.modules.loadcalc.enums.LoadingOrder;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Improved 3D bin packing algorithm using greedy placement with
 * space-fitting priority heuristic.
 *
 * Improvements over naive version:
 * 1. Best-Fit-Decreasing: sorts items by volume (largest first)
 * 2. Multi-dimensional fitting score: prefers spaces where the item fits tightly
 * 3. Better space splitting: creates right/front/top subspaces with proper bounds
 * 4. Multi-container support via external orchestration
 */
@Slf4j
@Component
public class ThreeDLoadingAlgorithm {

    @Data
    @Builder
    public static class Placement {
        private double x, y, z;
        private double length, width, height;
        private double rotX, rotY, rotZ;
    }

    @Data
    @Builder
    public static class LoadingPlan {
        private boolean success;
        private String message;
        private List<PlacedCargo> placedCargos;
        private double totalVolume;
        private double totalWeight;
        private int totalPieces;
        private double spaceUtilization;
        private double weightUtilization;
    }

    public LoadingPlan calculateLoading(Equipment equipment, List<Cargo> cargos, List<PackingRule> rules) {
        if (equipment == null || cargos == null || cargos.isEmpty()) {
            return LoadingPlan.builder()
                    .success(false)
                    .message("No equipment or cargo defined")
                    .placedCargos(new ArrayList<>())
                    .build();
        }

        Double containerL = equipment.getEffectiveLength();
        Double containerW = equipment.getEffectiveWidth();
        Double containerH = equipment.getEffectiveHeight();
        double maxPayload = equipment.getMaxPayload() != null ? equipment.getMaxPayload() : Double.MAX_VALUE;

        if (containerL == null || containerW == null || containerH == null) {
            return LoadingPlan.builder()
                    .success(false)
                    .message("Equipment dimensions not defined")
                    .placedCargos(new ArrayList<>())
                    .build();
        }

        double containerVolume = containerL * containerW * containerH;
        Map<String, PackingRule> ruleMap = new HashMap<>();
        if (rules != null) {
            for (PackingRule r : rules) {
                ruleMap.put(r.getCargoId(), r);
            }
        }

        List<CargoItem> items = new ArrayList<>();
        for (Cargo c : cargos) {
            if (Boolean.FALSE.equals(c.getIncludeInLoading())) continue;
            PackingRule rule = ruleMap.get(c.getId());
            if (rule != null && Boolean.FALSE.equals(rule.getIncludeInLoading())) continue;

            int qty = c.getQuantity() != null ? c.getQuantity() : 1;
            for (int i = 0; i < qty; i++) {
                items.add(new CargoItem(c, rule, i + 1));
            }
        }

        // Sort based on loading order
        items.sort((a, b) -> {
            LoadingOrder loA = a.rule != null ? a.rule.getLoadingOrder() : LoadingOrder.OPTIMIZED;
            LoadingOrder loB = b.rule != null ? b.rule.getLoadingOrder() : LoadingOrder.OPTIMIZED;
            if (loA == loB && loA == LoadingOrder.OPTIMIZED) {
                double volA = getVolume(a.cargo);
                double volB = getVolume(b.cargo);
                return Double.compare(volB, volA); // largest first
            }
            return Integer.compare(loA.ordinal(), loB.ordinal());
        });

        List<Space> spaces = new ArrayList<>();
        spaces.add(new Space(0, 0, 0, containerL, containerW, containerH));

        List<PlacedCargo> placed = new ArrayList<>();
        double totalWeight = 0;
        int placedCount = 0;

        for (CargoItem item : items) {
            if (totalWeight >= maxPayload) {
                log.debug("Payload limit reached");
                break;
            }

            Dimensions dims = getAllowedDimensions(item.cargo, item.rule);
            if (dims == null) continue;

            boolean stackUnder = item.cargo.getStackUnder() != null ? item.cargo.getStackUnder() : true;
            boolean stackOnTop = item.cargo.getStackOnTop() != null ? item.cargo.getStackOnTop() : true;
            boolean noUnderstack = item.rule != null && Boolean.TRUE.equals(item.rule.getNoUnderstack());
            boolean noOverstack = item.rule != null && Boolean.TRUE.equals(item.rule.getNoOverstack());

            Placement best = findBestPlacement(spaces, dims, containerL, containerW, containerH, stackUnder, noUnderstack, placed, ruleMap);
            if (best == null) {
                log.debug("Could not place cargo piece {}", item.pieceNo);
                continue;
            }

            PlacedCargo pc = PlacedCargo.builder()
                    .cargoId(item.cargo.getId())
                    .cargoName(item.cargo.getName())
                    .pieceNo(item.pieceNo)
                    .posX(best.x)
                    .posY(best.y)
                    .posZ(best.z)
                    .length(best.length)
                    .width(best.width)
                    .height(best.height)
                    .rotationX(best.rotX)
                    .rotationY(best.rotY)
                    .rotationZ(best.rotZ)
                    .color(item.cargo.getColor())
                    .weight(item.cargo.getWeightPerPiece())
                    .build();

            placed.add(pc);
            totalWeight += item.cargo.getWeightPerPiece() != null ? item.cargo.getWeightPerPiece() : 0;
            placedCount++;

            boolean allowStackOnTop = stackOnTop && !noOverstack;
            spaces = updateSpaces(spaces, best, allowStackOnTop);
        }

        double loadedVolume = placed.stream()
                .mapToDouble(p -> p.getLength() * p.getWidth() * p.getHeight())
                .sum();

        double spaceUtil = containerVolume > 0 ? (loadedVolume / containerVolume) * 100 : 0;
        double weightUtil = maxPayload > 0 && maxPayload < Double.MAX_VALUE ? (totalWeight / maxPayload) * 100 : 0;

        String message = placedCount == items.size()
                ? "All cargo placed successfully"
                : String.format("Placed %d of %d pieces", placedCount, items.size());

        return LoadingPlan.builder()
                .success(placedCount > 0)
                .message(message)
                .placedCargos(placed)
                .totalVolume(loadedVolume / 1_000_000.0)
                .totalWeight(totalWeight)
                .totalPieces(placedCount)
                .spaceUtilization(spaceUtil)
                .weightUtilization(weightUtil)
                .build();
    }

    private double getVolume(Cargo cargo) {
        if (cargo.getLength() != null && cargo.getWidth() != null && cargo.getHeight() != null) {
            return cargo.getLength() * cargo.getWidth() * cargo.getHeight();
        }
        return 0;
    }

    private Dimensions getAllowedDimensions(Cargo cargo, PackingRule rule) {
        double l = cargo.getLength() != null ? cargo.getLength() : 0;
        double w = cargo.getWidth() != null ? cargo.getWidth() : 0;
        double h = cargo.getHeight() != null ? cargo.getHeight() : 0;

        if (l <= 0 || w <= 0 || h <= 0) return null;

        List<double[]> orientations = new ArrayList<>();

        if (Boolean.FALSE.equals(cargo.getRotationAllowed())) {
            orientations.add(new double[]{l, w, h, 0, 0, 0});
            return new Dimensions(orientations);
        }

        if (rule == null || Boolean.TRUE.equals(rule.getStandard0Allowed())) {
            orientations.add(new double[]{l, w, h, 0, 0, 0});
        }
        if (rule == null || Boolean.TRUE.equals(rule.getStandard90Allowed())) {
            orientations.add(new double[]{w, l, h, 0, 0, 90});
        }
        if (rule != null && Boolean.TRUE.equals(rule.getTurnUp0Allowed())) {
            orientations.add(new double[]{l, h, w, 90, 0, 0});
        }
        if (rule != null && Boolean.TRUE.equals(rule.getTurnUp90Allowed())) {
            orientations.add(new double[]{h, l, w, 90, 0, 90});
        }
        if (rule != null && Boolean.TRUE.equals(rule.getTurnSide0Allowed())) {
            orientations.add(new double[]{h, w, l, 0, 90, 0});
        }
        if (rule != null && Boolean.TRUE.equals(rule.getTurnSide90Allowed())) {
            orientations.add(new double[]{w, h, l, 0, 90, 90});
        }

        if (orientations.isEmpty()) {
            orientations.add(new double[]{l, w, h, 0, 0, 0});
        }

        return new Dimensions(orientations);
    }

    /**
     * Find best placement using a fitting-priority heuristic.
     * Priority:
     * 1. Lowest Z (bottom layers first)
     * 2. Best dimensional fit (minimize wasted space)
     * 3. Lowest Y (front-first within same layer)
     * 4. Lowest X (left-first)
     */
    private Placement findBestPlacement(List<Space> spaces, Dimensions dims, double containerL, double containerW, double containerH, boolean stackUnder, boolean noUnderstack, List<PlacedCargo> placed, Map<String, PackingRule> ruleMap) {
        Placement best = null;
        double bestMetric = Double.MAX_VALUE;

        for (Space space : spaces) {
            if ((!stackUnder || noUnderstack) && space.z > 0.001) {
                continue;
            }
            for (double[] orient : dims.orientations) {
                double l = orient[0], w = orient[1], h = orient[2];
                double rx = orient[3], ry = orient[4], rz = orient[5];

                if (l <= space.l && w <= space.w && h <= space.h) {
                    if (space.z > 0.001 && isBlockedByNoOverstackBelow(space.x, space.y, space.z, l, w, placed, ruleMap)) {
                        continue;
                    }
                    // Metric: prioritize bottom layers, then best fit
                    double fitScore = (space.l - l) + (space.w - w) + (space.h - h);
                    double metric = space.z * 1_000_000 + fitScore * 100 + space.y * 10 + space.x;

                    if (metric < bestMetric) {
                        bestMetric = metric;
                        best = Placement.builder()
                                .x(space.x).y(space.y).z(space.z)
                                .length(l).width(w).height(h)
                                .rotX(rx).rotY(ry).rotZ(rz)
                                .build();
                    }
                }
            }
        }
        return best;
    }

    private boolean isBlockedByNoOverstackBelow(double x, double y, double z, double l, double w, List<PlacedCargo> placed, Map<String, PackingRule> ruleMap) {
        for (PlacedCargo pc : placed) {
            if (Math.abs(pc.getPosZ() + pc.getHeight() - z) < 0.01) {
                if (x < pc.getPosX() + pc.getLength() && x + l > pc.getPosX() &&
                    y < pc.getPosY() + pc.getWidth() && y + w > pc.getPosY()) {
                    PackingRule rule = ruleMap.get(pc.getCargoId());
                    if (rule != null && Boolean.TRUE.equals(rule.getNoOverstack())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Update spaces using guillotine-style splitting.
     * Creates up to 3 non-overlapping subspaces: right, front, top.
     * Then removes spaces that are fully contained within other spaces.
     */
    private List<Space> updateSpaces(List<Space> spaces, Placement p, boolean stackOnTop) {
        List<Space> newSpaces = new ArrayList<>();
        for (Space s : spaces) {
            if (!intersects(s, p)) {
                newSpaces.add(s);
                continue;
            }
            // Split into right, front, top subspaces
            if (p.x + p.length < s.x + s.l - 0.001) {
                newSpaces.add(new Space(p.x + p.length, s.y, s.z,
                        s.x + s.l - (p.x + p.length), s.w, s.h));
            }
            if (p.y + p.width < s.y + s.w - 0.001) {
                newSpaces.add(new Space(s.x, p.y + p.width, s.z,
                        p.length, s.y + s.w - (p.y + p.width), s.h));
            }
            if (stackOnTop && p.z + p.height < s.z + s.h - 0.001) {
                newSpaces.add(new Space(s.x, s.y, p.z + p.height,
                        p.length, p.width, s.z + s.h - (p.z + p.height)));
            }
        }
        newSpaces.removeIf(s -> s.l < 0.1 || s.w < 0.1 || s.h < 0.1);
        return cleanupSpaces(newSpaces);
    }

    /**
     * Remove spaces that are fully contained within another space.
     */
    private List<Space> cleanupSpaces(List<Space> spaces) {
        List<Space> cleaned = new ArrayList<>();
        for (int i = 0; i < spaces.size(); i++) {
            Space s = spaces.get(i);
            boolean contained = false;
            for (int j = 0; j < spaces.size(); j++) {
                if (i == j) continue;
                Space other = spaces.get(j);
                if (other.x <= s.x + 0.001 && other.y <= s.y + 0.001 && other.z <= s.z + 0.001 &&
                    other.x + other.l >= s.x + s.l - 0.001 &&
                    other.y + other.w >= s.y + s.w - 0.001 &&
                    other.z + other.h >= s.z + s.h - 0.001) {
                    contained = true;
                    break;
                }
            }
            if (!contained) {
                cleaned.add(s);
            }
        }
        return cleaned;
    }

    private boolean intersects(Space s, Placement p) {
        return p.x < s.x + s.l && p.x + p.length > s.x &&
                p.y < s.y + s.w && p.y + p.width > s.y &&
                p.z < s.z + s.h && p.z + p.height > s.z;
    }

    private static class CargoItem {
        final Cargo cargo;
        final PackingRule rule;
        final int pieceNo;

        CargoItem(Cargo cargo, PackingRule rule, int pieceNo) {
            this.cargo = cargo;
            this.rule = rule;
            this.pieceNo = pieceNo;
        }
    }

    private static class Dimensions {
        final List<double[]> orientations;

        Dimensions(List<double[]> orientations) {
            this.orientations = orientations;
        }
    }

    private static class Space {
        final double x, y, z;
        final double l, w, h;

        Space(double x, double y, double z, double l, double w, double h) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.l = l;
            this.w = w;
            this.h = h;
        }
    }
}
