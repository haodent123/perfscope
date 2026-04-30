package org.jeecg.modules.loadcalc.algorithm;

import org.jeecg.modules.loadcalc.entity.Cargo;
import org.jeecg.modules.loadcalc.entity.Equipment;
import org.jeecg.modules.loadcalc.entity.PackingRule;
import org.jeecg.modules.loadcalc.entity.PlacedCargo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Exact 3D bin packing algorithm for small instances (<= 8 pieces).
 * Uses depth-first search with branch-and-bound pruning to find
 * the placement that maximizes the number of placed pieces.
 */
@Slf4j
@Component
public class ExactPackingAlgorithm {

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

        Map<String, PackingRule> ruleMap = PackingUtils.buildRuleMap(rules);

        // Build feasible orientations for each cargo
        List<CargoWithOrientations> cargoList = new ArrayList<>();
        for (Cargo cargo : cargos) {
            if (Boolean.FALSE.equals(cargo.getIncludeInLoading())) continue;
            PackingRule rule = ruleMap.get(cargo.getId());
            if (rule != null && Boolean.FALSE.equals(rule.getIncludeInLoading())) continue;

            List<PackingUtils.Orientation> feasible = PackingUtils.progressiveFilter(cargo, rule, cL, cW, cH);
            if (!feasible.isEmpty()) {
                cargoList.add(new CargoWithOrientations(cargo, rule, feasible));
            }
        }

        if (cargoList.isEmpty()) {
            return buildEmptyPlan("No cargo fits in this container");
        }

        // Sort by volume descending (largest first) - reduces search depth
        cargoList.sort((a, b) -> Double.compare(PackingUtils.getVolume(b.cargo), PackingUtils.getVolume(a.cargo)));

        // Expand to individual pieces
        List<ItemToPlace> items = new ArrayList<>();
        for (CargoWithOrientations cwo : cargoList) {
            int qty = cwo.cargo.getQuantity() != null ? cwo.cargo.getQuantity() : 1;
            boolean noUnderstack = cwo.rule != null && Boolean.TRUE.equals(cwo.rule.getNoUnderstack());
            boolean noOverstack = cwo.rule != null && Boolean.TRUE.equals(cwo.rule.getNoOverstack());
            for (int i = 0; i < qty; i++) {
                items.add(new ItemToPlace(cwo.cargo, cwo.orientations, i + 1, noUnderstack, noOverstack));
            }
        }

        if (items.isEmpty()) {
            return buildEmptyPlan("No items to place");
        }

        // Run DFS with branch-and-bound
        bestResult = new BestResult();
        List<PlacedBoxWithCargo> placed = new ArrayList<>();
        List<PackingUtils.CornerPoint> corners = new ArrayList<>();
        corners.add(new PackingUtils.CornerPoint(0, 0, 0));

        long startTime = System.currentTimeMillis();
        dfs(items, 0, placed, corners, 0, 0.0, 0.0, cL, cW, cH, maxPayload);
        long duration = System.currentTimeMillis() - startTime;
        log.debug("ExactPackingAlgorithm: searched {} items in {}ms, best placed: {}",
                items.size(), duration, bestResult.placedCount);

        if (bestResult.placedCount == 0) {
            return buildEmptyPlan("Could not place any cargo");
        }

        int totalPieces = items.size();
        double spaceUtil = containerVolume > 0 ? (bestResult.totalVolume / containerVolume) * 100 : 0;
        double weightUtil = maxPayload > 0 && maxPayload < Double.MAX_VALUE
                ? (bestResult.totalWeight / maxPayload) * 100 : 0;

        String message = bestResult.placedCount == totalPieces
                ? "All cargo placed successfully (exact)"
                : String.format("Placed %d of %d pieces (exact)", bestResult.placedCount, totalPieces);

        return ThreeDLoadingAlgorithm.LoadingPlan.builder()
                .success(true)
                .message(message)
                .placedCargos(bestResult.placedCargos)
                .totalVolume(bestResult.totalVolume / 1_000_000.0)
                .totalWeight(bestResult.totalWeight)
                .totalPieces(bestResult.placedCount)
                .spaceUtilization(spaceUtil)
                .weightUtilization(weightUtil)
                .build();
    }

    // ========== DFS with Branch-and-Bound ==========

    private BestResult bestResult;

    private void dfs(List<ItemToPlace> items, int index,
                     List<PlacedBoxWithCargo> placed,
                     List<PackingUtils.CornerPoint> corners,
                     int placedCount, double currentWeight, double currentVolume,
                     double cL, double cW, double cH, double maxPayload) {

        // Branch-and-bound: even if all remaining items fit, can we beat the best?
        if (placedCount + (items.size() - index) <= bestResult.placedCount) {
            return;
        }

        // Weight limit check
        if (currentWeight >= maxPayload) {
            return;
        }

        // Terminal condition: all items processed
        if (index == items.size()) {
            if (placedCount > bestResult.placedCount) {
                saveBestResult(placed, placedCount, currentWeight, currentVolume);
            }
            return;
        }

        ItemToPlace item = items.get(index);

        // Try to place current item
        for (PackingUtils.Orientation orient : item.orientations) {
            for (PackingUtils.CornerPoint cp : corners) {
                double x = cp.x, y = cp.y, z = cp.z;
                double dx = orient.dx, dy = orient.dy, dz = orient.dz;

                // Container bounds
                if (x + dx > cL + 0.01 || y + dy > cW + 0.01 || z + dz > cH + 0.01) continue;

                // Build PlacedBox list for utility checks
                List<PackingUtils.PlacedBox> boxes = new ArrayList<>(placed.size());
                for (PlacedBoxWithCargo pb : placed) {
                    boxes.add(new PackingUtils.PlacedBox(pb.x, pb.y, pb.z, pb.dx, pb.dy, pb.dz, pb.noOverstack));
                }

                // Collision
                if (PackingUtils.overlapsAny(x, y, z, dx, dy, dz, boxes)) continue;

                // Stacking constraints
                if (item.noUnderstack && z > 0.01) continue;
                if (PackingUtils.isBlockedByNoOverstack(x, y, z, dx, dy, dz, boxes)) continue;

                // Support constraint
                if (!PackingUtils.isSupported(x, y, z, dx, dy, boxes)) continue;

                // Place
                PlacedBoxWithCargo box = new PlacedBoxWithCargo(
                        x, y, z, dx, dy, dz, item.noOverstack,
                        item.cargo, item.pieceNo,
                        orient.rotX, orient.rotY, orient.rotZ);
                placed.add(box);

                // Generate new corners (copy list for recursion)
                List<PackingUtils.CornerPoint> newCorners = new ArrayList<>(corners);
                PackingUtils.generateCornerPoints(newCorners,
                        new PackingUtils.PlacedBox(x, y, z, dx, dy, dz, item.noOverstack),
                        boxes, cL, cW, cH);
                PackingUtils.pruneCornerPoints(newCorners, boxes, cL, cW, cH);

                double itemWeight = item.cargo.getWeightPerPiece() != null ? item.cargo.getWeightPerPiece() : 0;
                double itemVolume = dx * dy * dz;

                dfs(items, index + 1, placed, newCorners,
                        placedCount + 1, currentWeight + itemWeight, currentVolume + itemVolume,
                        cL, cW, cH, maxPayload);

                // Backtrack
                placed.remove(placed.size() - 1);
            }
        }

        // Also try skipping current item (may not fit anywhere)
        dfs(items, index + 1, placed, corners, placedCount, currentWeight, currentVolume,
                cL, cW, cH, maxPayload);
    }

    private void saveBestResult(List<PlacedBoxWithCargo> placed,
                                 int placedCount, double totalWeight, double totalVolume) {
        List<PlacedCargo> result = new ArrayList<>();
        for (PlacedBoxWithCargo box : placed) {
            result.add(PlacedCargo.builder()
                    .cargoId(box.cargo.getId())
                    .cargoName(box.cargo.getName())
                    .pieceNo(box.pieceNo)
                    .posX(box.x)
                    .posY(box.y)
                    .posZ(box.z)
                    .length(box.dx)
                    .width(box.dy)
                    .height(box.dz)
                    .rotationX(box.rotX)
                    .rotationY(box.rotY)
                    .rotationZ(box.rotZ)
                    .color(box.cargo.getColor())
                    .weight(box.cargo.getWeightPerPiece())
                    .build());
        }
        bestResult = new BestResult(result, placedCount, totalWeight, totalVolume);
    }

    // ========== Utility Methods ==========

    private ThreeDLoadingAlgorithm.LoadingPlan buildEmptyPlan(String message) {
        return ThreeDLoadingAlgorithm.LoadingPlan.builder()
                .success(false)
                .message(message)
                .placedCargos(new ArrayList<>())
                .build();
    }

    // ========== Data Classes ==========

    private static class CargoWithOrientations {
        final Cargo cargo;
        final PackingRule rule;
        final List<PackingUtils.Orientation> orientations;

        CargoWithOrientations(Cargo cargo, PackingRule rule, List<PackingUtils.Orientation> orientations) {
            this.cargo = cargo;
            this.rule = rule;
            this.orientations = orientations;
        }
    }

    private static class ItemToPlace {
        final Cargo cargo;
        final List<PackingUtils.Orientation> orientations;
        final int pieceNo;
        final boolean noUnderstack;
        final boolean noOverstack;

        ItemToPlace(Cargo cargo, List<PackingUtils.Orientation> orientations, int pieceNo,
                    boolean noUnderstack, boolean noOverstack) {
            this.cargo = cargo;
            this.orientations = orientations;
            this.pieceNo = pieceNo;
            this.noUnderstack = noUnderstack;
            this.noOverstack = noOverstack;
        }
    }

    private static class PlacedBoxWithCargo {
        final double x, y, z;
        final double dx, dy, dz;
        final boolean noOverstack;
        final Cargo cargo;
        final int pieceNo;
        final double rotX, rotY, rotZ;

        PlacedBoxWithCargo(double x, double y, double z, double dx, double dy, double dz,
                            boolean noOverstack, Cargo cargo, int pieceNo,
                            double rotX, double rotY, double rotZ) {
            this.x = x; this.y = y; this.z = z;
            this.dx = dx; this.dy = dy; this.dz = dz;
            this.noOverstack = noOverstack;
            this.cargo = cargo;
            this.pieceNo = pieceNo;
            this.rotX = rotX; this.rotY = rotY; this.rotZ = rotZ;
        }
    }

    private static class BestResult {
        List<PlacedCargo> placedCargos;
        int placedCount;
        double totalWeight;
        double totalVolume;

        BestResult() {
            this.placedCargos = new ArrayList<>();
            this.placedCount = 0;
            this.totalWeight = 0;
            this.totalVolume = 0;
        }

        BestResult(List<PlacedCargo> placedCargos, int placedCount, double totalWeight, double totalVolume) {
            this.placedCargos = placedCargos;
            this.placedCount = placedCount;
            this.totalWeight = totalWeight;
            this.totalVolume = totalVolume;
        }
    }
}
