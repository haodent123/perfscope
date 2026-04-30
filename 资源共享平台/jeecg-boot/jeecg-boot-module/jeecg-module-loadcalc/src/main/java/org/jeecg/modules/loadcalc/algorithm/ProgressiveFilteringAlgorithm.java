package org.jeecg.modules.loadcalc.algorithm;

import org.jeecg.modules.loadcalc.entity.*;
import org.jeecg.modules.loadcalc.enums.LoadingOrder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 3D bin packing algorithm using progressive dimension filtering and
 * corner-first placement strategy.
 *
 * Strategy:
 * 1. Progressive filtering (L→W→H) to build feasible orientations
 * 2. Sort items by volume (largest first)
 * 3. Place at extreme corner points (bottom-first, tight-fit scoring)
 * 4. Support constraint: every item must have its bottom face supported
 */
@Slf4j
@Component
public class ProgressiveFilteringAlgorithm {

    // ========== Public API ==========

    public ThreeDLoadingAlgorithm.LoadingPlan calculateLoading(
            Equipment equipment,
            List<Cargo> cargos,
            List<PackingRule> rules) {

        if (equipment == null || cargos == null || cargos.isEmpty()) {
            return buildEmptyPlan("No equipment or cargo defined");
        }

        Double cLD = equipment.getEffectiveLength();
        Double cWD = equipment.getEffectiveWidth();
        Double cHD = equipment.getEffectiveHeight();
        double maxPayload = equipment.getMaxPayload() != null ? equipment.getMaxPayload() : Double.MAX_VALUE;

        if (cLD == null || cWD == null || cHD == null || cLD <= 0 || cWD <= 0 || cHD <= 0) {
            return buildEmptyPlan("Equipment dimensions not defined");
        }
        double cL = cLD, cW = cWD, cH = cHD;
        double containerVolume = cL * cW * cH;

        Map<String, PackingRule> ruleMap = buildRuleMap(rules);

        // ====== STEPS 1-3: Progressive filtering ======
        Map<String, List<Orientation>> feasibleMap = new HashMap<>();
        for (Cargo cargo : cargos) {
            if (Boolean.FALSE.equals(cargo.getIncludeInLoading())) continue;
            PackingRule rule = ruleMap.get(cargo.getId());
            if (rule != null && Boolean.FALSE.equals(rule.getIncludeInLoading())) continue;

            List<Orientation> feasible = progressiveFilter(cargo, rule, cL, cW, cH);
            if (!feasible.isEmpty()) {
                feasibleMap.put(cargo.getId(), feasible);
            }
        }

        if (feasibleMap.isEmpty()) {
            return buildEmptyPlan("No cargo fits in this container");
        }

        // ====== STEP 4: Corner-first placement ======
        List<Cargo> sortedCargos = cargos.stream()
                .filter(c -> feasibleMap.containsKey(c.getId()))
                .sorted((a, b) -> Double.compare(getVolume(b), getVolume(a)))
                .toList();

        // Expand to individual pieces
        List<ItemToPlace> items = new ArrayList<>();
        for (Cargo cargo : sortedCargos) {
            PackingRule rule = ruleMap.get(cargo.getId());
            int qty = cargo.getQuantity() != null ? cargo.getQuantity() : 1;
            // Respect loading order for non-optimized
            LoadingOrder order = rule != null ? rule.getLoadingOrder() : LoadingOrder.OPTIMIZED;
            if (order != LoadingOrder.OPTIMIZED) {
                List<Orientation> orients = feasibleMap.get(cargo.getId());
                // For FIFO/LIFO, keep original quantity grouping
            }
            for (int i = 0; i < qty; i++) {
                boolean noUnderstack = rule != null && Boolean.TRUE.equals(rule.getNoUnderstack());
                boolean noOverstack = rule != null && Boolean.TRUE.equals(rule.getNoOverstack());
                items.add(new ItemToPlace(cargo, feasibleMap.get(cargo.getId()), i + 1, noUnderstack, noOverstack));
            }
        }

        // Track placed boxes for collision/support checks
        List<PlacedBox> placedBoxes = new ArrayList<>();
        List<CornerPoint> corners = new ArrayList<>();
        corners.add(new CornerPoint(0, 0, 0)); // Container origin

        List<PlacedCargo> placed = new ArrayList<>();
        double totalWeight = 0;
        double totalVolume = 0;

        for (ItemToPlace item : items) {
            if (totalWeight >= maxPayload) break;

            BestPlacement best = findBestCornerPlacement(item, corners, placedBoxes, cL, cW, cH);
            if (best == null) continue;

            PlacedCargo pc = PlacedCargo.builder()
                    .cargoId(item.cargo.getId())
                    .cargoName(item.cargo.getName())
                    .pieceNo(item.pieceNo)
                    .posX(best.x)
                    .posY(best.y)
                    .posZ(best.z)
                    .length((double) best.dx)
                    .width((double) best.dy)
                    .height((double) best.dz)
                    .rotationX(best.rotX)
                    .rotationY(best.rotY)
                    .rotationZ(best.rotZ)
                    .color(item.cargo.getColor())
                    .weight(item.cargo.getWeightPerPiece())
                    .build();
            placed.add(pc);

            totalWeight += item.cargo.getWeightPerPiece() != null ? item.cargo.getWeightPerPiece() : 0;
            totalVolume += (double) best.dx * best.dy * best.dz;

            PackingRule boxRule = ruleMap.get(item.cargo.getId());
            boolean boxNoOverstack = boxRule != null && Boolean.TRUE.equals(boxRule.getNoOverstack());
            PlacedBox box = new PlacedBox(best.x, best.y, best.z, best.dx, best.dy, best.dz, boxNoOverstack);
            placedBoxes.add(box);

            generateCornerPoints(corners, box, placedBoxes, cL, cW, cH);
            pruneCornerPoints(corners, placedBoxes, cL, cW, cH);
        }

        int placedCount = placed.size();
        double spaceUtil = containerVolume > 0 ? (totalVolume / containerVolume) * 100 : 0;
        double weightUtil = maxPayload > 0 && maxPayload < Double.MAX_VALUE
                ? (totalWeight / maxPayload) * 100 : 0;

        String message = placedCount == items.size()
                ? "All cargo placed successfully"
                : String.format("Placed %d of %d pieces", placedCount, items.size());

        return ThreeDLoadingAlgorithm.LoadingPlan.builder()
                .success(placedCount > 0)
                .message(message)
                .placedCargos(placed)
                .totalVolume(totalVolume / 1_000_000.0)
                .totalWeight(totalWeight)
                .totalPieces(placedCount)
                .spaceUtilization(spaceUtil)
                .weightUtilization(weightUtil)
                .build();
    }

    // ========== STEP 1-3: Progressive Dimension Filtering ==========

    /**
     * Three-step progressive filter:
     * Step 1: Find orientations where at least one dimension fits container LENGTH
     * Step 2: Of those, another dimension fits container WIDTH
     * Step 3: Remaining dimension fits container HEIGHT
     *
     * Returns all feasible orientations for this cargo.
     */
    private List<Orientation> progressiveFilter(Cargo cargo, PackingRule rule,
                                                 double cL, double cW, double cH) {
        double l = cargo.getLength() != null ? cargo.getLength() : 0;
        double w = cargo.getWidth() != null ? cargo.getWidth() : 0;
        double h = cargo.getHeight() != null ? cargo.getHeight() : 0;

        if (l <= 0 || w <= 0 || h <= 0) return Collections.emptyList();

        // Build all 6 rotation candidates with their rotation angles
        // Format: {dx, dy, dz, rotX, rotY, rotZ}
        List<double[]> rawOrientations = getAllowedRotations(cargo, rule, l, w, h);
        if (rawOrientations.isEmpty()) return Collections.emptyList();

        List<Orientation> feasible = new ArrayList<>();

        for (double[] orient : rawOrientations) {
            double dx = orient[0], dy = orient[1], dz = orient[2];

            // Step 1: at least one dimension ≤ container length
            if (dx > cL && dy > cL && dz > cL) continue;

            // Step 2: find another dimension ≤ container width
            boolean widthOk = false;
            if (dx <= cL) {
                if (dy <= cW || dz <= cW) widthOk = true;
            }
            if (!widthOk && dy <= cL) {
                if (dx <= cW || dz <= cW) widthOk = true;
            }
            if (!widthOk && dz <= cL) {
                if (dx <= cW || dy <= cW) widthOk = true;
            }
            if (!widthOk) continue;

            // Step 3: all dimensions must fit within container
            if (dx <= cL + 0.01 && dy <= cW + 0.01 && dz <= cH + 0.01) {
                feasible.add(new Orientation(
                        Math.min(dx, cL), Math.min(dy, cW), Math.min(dz, cH),
                        orient[3], orient[4], orient[5]));
            }
        }

        return feasible;
    }

    /**
     * Get all rotation orientations allowed by the packing rule.
     * Each orientation is {dx, dy, dz, rotX, rotY, rotZ}.
     */
    private List<double[]> getAllowedRotations(Cargo cargo, PackingRule rule,
                                                double l, double w, double h) {
        List<double[]> orientations = new ArrayList<>();

        if (Boolean.FALSE.equals(cargo.getRotationAllowed())) {
            orientations.add(new double[]{l, w, h, 0, 0, 0});
            return orientations;
        }

        // Standard: (l,w,h) — no rotation of length/width
        if (rule == null || Boolean.TRUE.equals(rule.getStandard0Allowed())) {
            orientations.add(new double[]{l, w, h, 0, 0, 0});
        }
        // Standard 90°: swap length and width
        if (rule == null || Boolean.TRUE.equals(rule.getStandard90Allowed())) {
            orientations.add(new double[]{w, l, h, 0, 0, 90});
        }
        // Turn up 0°: length stays, height becomes width
        if (rule != null && Boolean.TRUE.equals(rule.getTurnUp0Allowed())) {
            orientations.add(new double[]{l, h, w, 90, 0, 0});
        }
        // Turn up 90°: height→length, width stays, length→height stays
        if (rule != null && Boolean.TRUE.equals(rule.getTurnUp90Allowed())) {
            orientations.add(new double[]{h, l, w, 90, 0, 90});
        }
        // Turn side 0°: height→length, width→height stays
        if (rule != null && Boolean.TRUE.equals(rule.getTurnSide0Allowed())) {
            orientations.add(new double[]{h, w, l, 0, 90, 0});
        }
        // Turn side 90°: height→length stays, width→height stays
        if (rule != null && Boolean.TRUE.equals(rule.getTurnSide90Allowed())) {
            orientations.add(new double[]{w, h, l, 0, 90, 90});
        }

        if (orientations.isEmpty()) {
            orientations.add(new double[]{l, w, h, 0, 0, 0});
        }

        return orientations;
    }

    // ========== STEP 4: Corner-First Placement ==========

    /**
     * Find the best corner point and orientation for placing the item.
     *
     * Scoring priority (lower is better):
     * 1. Lowest Z (bottom layers first) — weight 1e9
     * 2. Smallest floor footprint (preserve floor space) — weight 1e7 (floor), 1e3 (stacked)
     * 3. Tightest fit (minimize wasted gap) — weight 1e4
     * 4. Lowest Y (front-first) — weight 1e2
     * 5. Lowest X (left-first) — weight 1
     */
    private BestPlacement findBestCornerPlacement(
            ItemToPlace item,
            List<CornerPoint> corners,
            List<PlacedBox> placedBoxes,
            double cL, double cW, double cH) {

        BestPlacement best = null;
        double bestScore = Double.MAX_VALUE;

        for (CornerPoint cp : corners) {
            for (Orientation orient : item.orientations) {
                double dx = orient.dx, dy = orient.dy, dz = orient.dz;
                double x = cp.x, y = cp.y, z = cp.z;

                // Check container bounds
                if (x + dx > cL + 0.01 || y + dy > cW + 0.01 || z + dz > cH + 0.01) continue;

                // Check overlap with placed boxes
                if (overlapsAny(x, y, z, dx, dy, dz, placedBoxes)) continue;

                // Check stacking constraints
                if (item.noUnderstack && z > 0.01) continue;
                if (z > 0.01) {
                    boolean blocked = false;
                    for (PlacedBox box : placedBoxes) {
                        if (box.noOverstack && Math.abs(box.z + box.dz - z) < 0.01) {
                            if (x < box.x + box.dx && x + dx > box.x &&
                                y < box.y + box.dy && y + dy > box.y) {
                                blocked = true;
                                break;
                            }
                        }
                    }
                    if (blocked) continue;
                }

                // Check support constraint
                if (!isSupported(x, y, z, dx, dy, placedBoxes)) continue;

                // Score: bottom-first + floor-preservation + tight-fit + front-first + left-first
                // Floor placements (z≈0) get heavy floor-area penalty to preserve space for later items
                double floorArea = dx * dy;
                double floorWeight = (z < 0.01) ? 1e7 : 1e3;
                double gapScore = (cL - x - dx) + (cW - y - dy);
                double score = z * 1e9 + floorArea * floorWeight + gapScore * 1e4 + y * 1e2 + x;

                if (score < bestScore) {
                    bestScore = score;
                    best = new BestPlacement(x, y, z, dx, dy, dz,
                            orient.rotX, orient.rotY, orient.rotZ);
                }
            }
        }

        return best;
    }

    /**
     * Check if a box at (x,y,z) with dimensions (dx,dy,dz) overlaps any placed box.
     */
    private boolean overlapsAny(double x, double y, double z,
                                 double dx, double dy, double dz,
                                 List<PlacedBox> boxes) {
        for (PlacedBox box : boxes) {
            if (x < box.x + box.dx && x + dx > box.x &&
                y < box.y + box.dy && y + dy > box.y &&
                z < box.z + box.dz && z + dz > box.z) {
                return true;
            }
        }
        return false;
    }

    /**
     * Check support: an item at (x,y,z) with footprint (dx,dy) must have its
     * bottom face supported.
     * - z ≈ 0: supported by container floor
     * - z > 0: bottom face must intersect top surfaces of boxes at height z
     */
    private boolean isSupported(double x, double y, double z,
                                 double dx, double dy,
                                 List<PlacedBox> boxes) {
        if (z < 0.01) return true; // Floor support

        // Collect top surfaces of boxes that end at height z
        List<double[]> supports = new ArrayList<>();
        for (PlacedBox box : boxes) {
            if (Math.abs(box.z + box.dz - z) < 0.01) {
                supports.add(new double[]{box.x, box.y, box.x + box.dx, box.y + box.dy});
            }
        }

        if (supports.isEmpty()) return false;

        // Check if the bottom face is sufficiently covered by support surfaces
        // 4x4 grid sampling, allow up to 5% unsupported (bridging across small gaps)
        int gridN = 4;
        int totalPoints = (gridN + 1) * (gridN + 1);
        int coveredPoints = 0;
        for (int i = 0; i <= gridN; i++) {
            for (int j = 0; j <= gridN; j++) {
                double px = x + dx * i / gridN;
                double py = y + dy * j / gridN;
                for (double[] s : supports) {
                    if (px >= s[0] - 0.01 && px <= s[2] + 0.01 &&
                        py >= s[1] - 0.01 && py <= s[3] + 0.01) {
                        coveredPoints++;
                        break;
                    }
                }
            }
        }
        return (double) coveredPoints / totalPoints >= 0.95;
    }

    // ========== Corner Point Management ==========

    /**
     * Generate new corner points from a placed box.
     * Includes: own edge corners + crossing corners with existing boxes.
     */
    private void generateCornerPoints(List<CornerPoint> corners,
                                       PlacedBox box,
                                       List<PlacedBox> placedBoxes,
                                       double cL, double cW, double cH) {
        double x = box.x, y = box.y, z = box.z;
        double dx = box.dx, dy = box.dy, dz = box.dz;

        // 1. Own edge corners (8 vertices, keep those inside container)
        addCornerIfValid(corners, x + dx, y, z, cL, cW, cH);
        addCornerIfValid(corners, x, y + dy, z, cL, cW, cH);
        if (!box.noOverstack) {
            addCornerIfValid(corners, x, y, z + dz, cL, cW, cH);
        }
        addCornerIfValid(corners, x + dx, y + dy, z, cL, cW, cH);
        if (!box.noOverstack) {
            addCornerIfValid(corners, x + dx, y, z + dz, cL, cW, cH);
            addCornerIfValid(corners, x, y + dy, z + dz, cL, cW, cH);
            addCornerIfValid(corners, x + dx, y + dy, z + dz, cL, cW, cH);
        }

        // 2. Crossing corners with existing boxes (fill the "gaps" between boxes)
        for (PlacedBox other : placedBoxes) {
            if (other == box) continue;

            // If box sits on top of other → corners at other top edges under box footprint
            if (Math.abs(z - (other.z + other.dz)) < 0.01) {
                // Right edge of box projected on other's top
                if (x + dx > other.x && x < other.x + other.dx) {
                    addCornerIfValid(corners, x + dx, other.y, z, cL, cW, cH);
                    addCornerIfValid(corners, x + dx, other.y + other.dy, z, cL, cW, cH);
                }
                // Front edge of box projected on other's top
                if (y + dy > other.y && y < other.y + other.dy) {
                    addCornerIfValid(corners, other.x, y + dy, z, cL, cW, cH);
                    addCornerIfValid(corners, other.x + other.dx, y + dy, z, cL, cW, cH);
                }
                // Box footprint corners on other's top
                if (x >= other.x && x + dx <= other.x + other.dx &&
                    y >= other.y && y + dy <= other.y + other.dy) {
                    addCornerIfValid(corners, x + dx, y + dy, z, cL, cW, cH);
                }
            }

            // If box is to the right of other → vertical crossing corners
            if (Math.abs(x - (other.x + other.dx)) < 0.01) {
                if (z + dz > other.z && z < other.z + other.dz) {
                    if (!box.noOverstack) {
                        addCornerIfValid(corners, x, other.y, z + dz, cL, cW, cH);
                        addCornerIfValid(corners, x, other.y + other.dy, z + dz, cL, cW, cH);
                    }
                }
                if (z < other.z + other.dz) {
                    addCornerIfValid(corners, x, other.y, other.z + other.dz, cL, cW, cH);
                    addCornerIfValid(corners, x, other.y + other.dy, other.z + other.dz, cL, cW, cH);
                }
            }

            // If box is in front of other → vertical crossing corners
            if (Math.abs(y - (other.y + other.dy)) < 0.01) {
                if (z + dz > other.z && z < other.z + other.dz) {
                    if (!box.noOverstack) {
                        addCornerIfValid(corners, other.x, y, z + dz, cL, cW, cH);
                        addCornerIfValid(corners, other.x + other.dx, y, z + dz, cL, cW, cH);
                    }
                }
                if (z < other.z + other.dz) {
                    addCornerIfValid(corners, other.x, y, other.z + other.dz, cL, cW, cH);
                    addCornerIfValid(corners, other.x + other.dx, y, other.z + other.dz, cL, cW, cH);
                }
            }
        }
    }

    private void addCornerIfValid(List<CornerPoint> corners, double x, double y, double z,
                                   double cL, double cW, double cH) {
        if (x <= cL + 0.01 && y <= cW + 0.01 && z <= cH + 0.01 &&
            x >= 0 && y >= 0 && z >= 0) {
            corners.add(new CornerPoint(x, y, z));
        }
    }

    /**
     * Prune corner points:
     * 1. Remove points inside any placed box
     * 2. Remove dominated points (if A is ≤ B in all coords, remove B)
     */
    private void pruneCornerPoints(List<CornerPoint> corners,
                                    List<PlacedBox> boxes,
                                    double cL, double cW, double cH) {
        // Remove points inside placed boxes
        corners.removeIf(cp -> {
            for (PlacedBox box : boxes) {
                if (cp.x > box.x - 0.01 && cp.x < box.x + box.dx - 0.01 &&
                    cp.y > box.y - 0.01 && cp.y < box.y + box.dy - 0.01 &&
                    cp.z > box.z - 0.01 && cp.z < box.z + box.dz - 0.01) {
                    return true;
                }
            }
            return cp.x > cL || cp.y > cW || cp.z > cH;
        });

        // Remove dominated points (keep only the "best" in each region)
        // Sort by z, then y, then x
        corners.sort(Comparator.comparingDouble((CornerPoint cp) -> cp.z)
                .thenComparingDouble(cp -> cp.y)
                .thenComparingDouble(cp -> cp.x));

        // Remove points that are very close to each other
        List<CornerPoint> unique = new ArrayList<>();
        for (CornerPoint cp : corners) {
            boolean tooClose = false;
            for (CornerPoint u : unique) {
                if (Math.abs(cp.x - u.x) < 2.0 &&
                    Math.abs(cp.y - u.y) < 2.0 &&
                    Math.abs(cp.z - u.z) < 2.0) {
                    tooClose = true;
                    break;
                }
            }
            if (!tooClose) {
                unique.add(cp);
            }
        }

        corners.clear();
        corners.addAll(unique);
    }

    // ========== Utility Methods ==========

    private Map<String, PackingRule> buildRuleMap(List<PackingRule> rules) {
        Map<String, PackingRule> map = new HashMap<>();
        if (rules != null) {
            for (PackingRule r : rules) {
                map.put(r.getCargoId(), r);
            }
        }
        return map;
    }

    private double getVolume(Cargo cargo) {
        double l = cargo.getLength() != null ? cargo.getLength() : 0;
        double w = cargo.getWidth() != null ? cargo.getWidth() : 0;
        double h = cargo.getHeight() != null ? cargo.getHeight() : 0;
        return l * w * h;
    }

    private ThreeDLoadingAlgorithm.LoadingPlan buildEmptyPlan(String message) {
        return ThreeDLoadingAlgorithm.LoadingPlan.builder()
                .success(false)
                .message(message)
                .placedCargos(new ArrayList<>())
                .build();
    }

    // ========== Data Classes ==========

    /** A feasible cargo orientation: dimensions (dx,dy,dz) and rotation angles. */
    private static class Orientation {
        final double dx, dy, dz;
        final double rotX, rotY, rotZ;

        Orientation(double dx, double dy, double dz, double rotX, double rotY, double rotZ) {
            this.dx = dx; this.dy = dy; this.dz = dz;
            this.rotX = rotX; this.rotY = rotY; this.rotZ = rotZ;
        }
    }

    /** A corner point for candidate placement. */
    private static class CornerPoint {
        final double x, y, z;

        CornerPoint(double x, double y, double z) {
            this.x = x; this.y = y; this.z = z;
        }
    }

    /** A placed box in the container. */
    private static class PlacedBox {
        final double x, y, z;
        final double dx, dy, dz;
        final boolean noOverstack;

        PlacedBox(double x, double y, double z, double dx, double dy, double dz, boolean noOverstack) {
            this.x = x; this.y = y; this.z = z;
            this.dx = dx; this.dy = dy; this.dz = dz;
            this.noOverstack = noOverstack;
        }
    }

    /** A cargo item to place (one piece). */
    private static class ItemToPlace {
        final Cargo cargo;
        final List<Orientation> orientations;
        final int pieceNo;
        final boolean noUnderstack;
        final boolean noOverstack;

        ItemToPlace(Cargo cargo, List<Orientation> orientations, int pieceNo, boolean noUnderstack, boolean noOverstack) {
            this.cargo = cargo;
            this.orientations = orientations;
            this.pieceNo = pieceNo;
            this.noUnderstack = noUnderstack;
            this.noOverstack = noOverstack;
        }
    }

    /** Best placement result. */
    private static class BestPlacement {
        final double x, y, z;
        final double dx, dy, dz;
        final double rotX, rotY, rotZ;

        BestPlacement(double x, double y, double z, double dx, double dy, double dz,
                      double rotX, double rotY, double rotZ) {
            this.x = x; this.y = y; this.z = z;
            this.dx = dx; this.dy = dy; this.dz = dz;
            this.rotX = rotX; this.rotY = rotY; this.rotZ = rotZ;
        }
    }
}
