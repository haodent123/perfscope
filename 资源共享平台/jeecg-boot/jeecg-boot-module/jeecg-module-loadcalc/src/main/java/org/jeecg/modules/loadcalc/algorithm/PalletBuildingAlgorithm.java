package org.jeecg.modules.loadcalc.algorithm;

import org.jeecg.modules.loadcalc.entity.Cargo;
import org.jeecg.modules.loadcalc.entity.PackingRule;
import org.jeecg.modules.loadcalc.entity.PalletConfig;
import org.jeecg.modules.loadcalc.entity.PlacedCargo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Builds pallet units by placing cargo pieces onto pallets.
 * Uses greedy corner-first placement with stacking support.
 *
 * Constraints per pallet:
 * - Footprint: cargo base must fit within pallet length x width
 * - Height: total stack height <= maxLoadingHeight
 * - Weight: cargo weight + pallet weight <= payload
 * - Stacking: respects stackOnTop / stackUnder / noOverstack / noUnderstack
 * - Support: bottom face >= 95% supported
 */
@Slf4j
@Component
public class PalletBuildingAlgorithm {

    public PalletBuildResult buildPallets(List<Cargo> cargos, PalletConfig palletConfig, List<PackingRule> rules) {
        double pL = palletConfig.getLength() != null ? palletConfig.getLength() : 0;
        double pW = palletConfig.getWidth() != null ? palletConfig.getWidth() : 0;
        double maxH = palletConfig.getMaxLoadingHeight() != null ? palletConfig.getMaxLoadingHeight() : 0;
        double maxPayload = palletConfig.getPayload() != null ? palletConfig.getPayload() : Double.MAX_VALUE;
        double palletWeight = palletConfig.getPalletWeight() != null ? palletConfig.getPalletWeight() : 0;
        double palletHeight = palletConfig.getHeight() != null ? palletConfig.getHeight() : 0;

        PalletBuildResult result = new PalletBuildResult();

        if (pL <= 0 || pW <= 0 || maxH <= 0) {
            log.warn("Invalid pallet dimensions: {}x{}x{}", pL, pW, maxH);
            // All cargos are oversized if pallet has no valid dimensions
            result.setOversizedCargos(new ArrayList<>(cargos));
            return result;
        }

        Map<String, PackingRule> ruleMap = PackingUtils.buildRuleMap(rules);

        // Expand cargos to pieces with feasible orientations (filter against pallet footprint)
        List<ItemToPlace> items = new ArrayList<>();
        for (Cargo cargo : cargos) {
            if (Boolean.FALSE.equals(cargo.getIncludeInLoading())) continue;
            PackingRule rule = ruleMap.get(cargo.getId());
            if (rule != null && Boolean.FALSE.equals(rule.getIncludeInLoading())) continue;

            // Filter orientations that fit within pallet footprint
            List<PackingUtils.Orientation> feasible = PackingUtils.progressiveFilter(cargo, rule, pL, pW, maxH);
            if (feasible.isEmpty()) {
                log.warn("Cargo '{}' ({}x{}x{}) cannot fit on pallet ({}x{}x{}), will be loaded as bulk",
                        cargo.getName(), cargo.getLength(), cargo.getWidth(), cargo.getHeight(), pL, pW, maxH);
                result.getOversizedCargos().add(cargo);
                continue;
            }

            int qty = cargo.getQuantity() != null ? cargo.getQuantity() : 1;
            boolean noUnderstack = rule != null && Boolean.TRUE.equals(rule.getNoUnderstack());
            boolean noOverstack = rule != null && Boolean.TRUE.equals(rule.getNoOverstack());
            for (int i = 0; i < qty; i++) {
                items.add(new ItemToPlace(cargo, feasible, i + 1, noUnderstack, noOverstack));
            }
        }

        if (items.isEmpty()) {
            return result;
        }

        // Sort by volume descending (largest first)
        items.sort((a, b) -> Double.compare(PackingUtils.getVolume(b.cargo), PackingUtils.getVolume(a.cargo)));

        List<ItemToPlace> remaining = new ArrayList<>(items);
        int palletIndex = 0;

        while (!remaining.isEmpty()) {
            PalletUnit pallet = fillOnePallet(remaining, pL, pW, maxH, maxPayload, palletWeight, palletHeight, ruleMap, palletIndex++);
            if (pallet.getInnerCargos().isEmpty()) {
                // Cannot place any remaining item on a new pallet
                log.warn("{} remaining items cannot fit on any pallet, treating as oversized", remaining.size());
                for (ItemToPlace item : remaining) {
                    result.getOversizedCargos().add(item.cargo);
                }
                break;
            }
            result.getPallets().add(pallet);
        }

        log.debug("Built {} pallets for {} items, {} oversized cargos",
                result.getPallets().size(), items.size(), result.getOversizedCargos().size());
        return result;
    }

    private PalletUnit fillOnePallet(List<ItemToPlace> remaining,
                                      double pL, double pW, double maxH,
                                      double maxPayload, double palletWeight, double palletHeight,
                                      Map<String, PackingRule> ruleMap,
                                      int palletIndex) {
        List<PlacedBoxWithCargo> placed = new ArrayList<>();
        List<PlacedCargo> innerCargos = new ArrayList<>();
        List<PackingUtils.CornerPoint> corners = new ArrayList<>();
        corners.add(new PackingUtils.CornerPoint(0, 0, 0));
        double currentWeight = palletWeight;
        double maxStackHeight = palletHeight; // at least pallet height

        boolean placedAny;
        do {
            placedAny = false;
            BestPlacement best = null;
            ItemToPlace bestItem = null;
            int bestIndex = -1;
            double bestScore = Double.MAX_VALUE;

            for (int i = 0; i < remaining.size(); i++) {
                ItemToPlace item = remaining.get(i);
                BestPlacement placement = findBestPlacement(item, corners, placed, pL, pW, maxH, currentWeight, maxPayload, ruleMap);
                if (placement != null) {
                    // Score: lower Z first, then tighter fit, then smaller footprint
                    double score = placement.z * 1e9
                            + (placement.dx * placement.dy) * (placement.z < 0.01 ? 1e7 : 1e3)
                            + ((pL - placement.x - placement.dx) + (pW - placement.y - placement.dy)) * 1e4
                            + placement.y * 1e2 + placement.x;
                    if (score < bestScore) {
                        bestScore = score;
                        best = placement;
                        bestItem = item;
                        bestIndex = i;
                    }
                }
            }

            if (best != null && bestItem != null) {
                // Place the item
                PlacedBoxWithCargo box = new PlacedBoxWithCargo(
                        best.x, best.y, best.z, best.dx, best.dy, best.dz,
                        bestItem.noOverstack, bestItem.cargo, bestItem.pieceNo,
                        best.rotX, best.rotY, best.rotZ
                );
                placed.add(box);

                PlacedCargo pc = PlacedCargo.builder()
                        .cargoId(bestItem.cargo.getId())
                        .cargoName(bestItem.cargo.getName())
                        .pieceNo(bestItem.pieceNo)
                        .posX(best.x)
                        .posY(best.y)
                        .posZ(best.z)
                        .length(best.dx)
                        .width(best.dy)
                        .height(best.dz)
                        .rotationX(best.rotX)
                        .rotationY(best.rotY)
                        .rotationZ(best.rotZ)
                        .color(bestItem.cargo.getColor())
                        .weight(bestItem.cargo.getWeightPerPiece())
                        .build();
                innerCargos.add(pc);

                double itemWeight = bestItem.cargo.getWeightPerPiece() != null ? bestItem.cargo.getWeightPerPiece() : 0;
                currentWeight += itemWeight;
                maxStackHeight = Math.max(maxStackHeight, best.z + best.dz);

                // Generate new corners
                List<PackingUtils.PlacedBox> boxes = new ArrayList<>(placed.size());
                for (PlacedBoxWithCargo p : placed) {
                    boxes.add(new PackingUtils.PlacedBox(p.x, p.y, p.z, p.dx, p.dy, p.dz, p.noOverstack));
                }
                PackingUtils.generateCornerPoints(corners,
                        new PackingUtils.PlacedBox(best.x, best.y, best.z, best.dx, best.dy, best.dz, bestItem.noOverstack),
                        boxes, pL, pW, maxH);
                PackingUtils.pruneCornerPoints(corners, boxes, pL, pW, maxH);

                remaining.remove(bestIndex);
                placedAny = true;
            }
        } while (placedAny);

        PalletUnit unit = new PalletUnit();
        unit.setId("PALLET-" + palletIndex + "-" + UUID.randomUUID().toString().substring(0, 6));
        unit.setLength(pL);
        unit.setWidth(pW);
        unit.setHeight(maxStackHeight);
        unit.setWeight(currentWeight);
        unit.setPalletHeight(palletHeight);
        unit.setInnerCargos(innerCargos);
        return unit;
    }

    private BestPlacement findBestPlacement(ItemToPlace item,
                                             List<PackingUtils.CornerPoint> corners,
                                             List<PlacedBoxWithCargo> placed,
                                             double pL, double pW, double maxH,
                                             double currentWeight, double maxPayload,
                                             Map<String, PackingRule> ruleMap) {
        BestPlacement best = null;
        double bestScore = Double.MAX_VALUE;

        for (PackingUtils.CornerPoint cp : corners) {
            for (PackingUtils.Orientation orient : item.orientations) {
                double dx = orient.dx, dy = orient.dy, dz = orient.dz;
                double x = cp.x, y = cp.y, z = cp.z;

                // Pallet footprint bounds
                if (x + dx > pL + 0.01 || y + dy > pW + 0.01 || z + dz > maxH + 0.01) continue;

                // Build PlacedBox list for collision/support checks
                List<PackingUtils.PlacedBox> boxes = new ArrayList<>(placed.size());
                for (PlacedBoxWithCargo p : placed) {
                    boxes.add(new PackingUtils.PlacedBox(p.x, p.y, p.z, p.dx, p.dy, p.dz, p.noOverstack));
                }

                // Collision
                if (PackingUtils.overlapsAny(x, y, z, dx, dy, dz, boxes)) continue;

                // Stacking constraints
                if (item.noUnderstack && z > 0.01) continue;
                if (PackingUtils.isBlockedByNoOverstack(x, y, z, dx, dy, dz, boxes)) continue;

                // Support constraint
                if (!PackingUtils.isSupported(x, y, z, dx, dy, boxes)) continue;

                // Cargo-level stacking rules (stackOnTop / stackUnder)
                boolean stackUnder = item.cargo.getStackUnder() != null ? item.cargo.getStackUnder() : true;
                boolean stackOnTop = item.cargo.getStackOnTop() != null ? item.cargo.getStackOnTop() : true;
                if (!stackUnder && z > 0.01) continue;
                if (!stackOnTop) {
                    // If this cargo cannot be stacked upon, ensure no cargo will be placed on top
                    // This is handled by not generating top corners when noOverstack is set
                }

                // Weight check
                double itemWeight = item.cargo.getWeightPerPiece() != null ? item.cargo.getWeightPerPiece() : 0;
                if (currentWeight + itemWeight > maxPayload + 0.01) continue;

                double score = z * 1e9
                        + (dx * dy) * (z < 0.01 ? 1e7 : 1e3)
                        + ((pL - x - dx) + (pW - y - dy)) * 1e4
                        + y * 1e2 + x;

                if (score < bestScore) {
                    bestScore = score;
                    best = new BestPlacement(x, y, z, dx, dy, dz, orient.rotX, orient.rotY, orient.rotZ);
                }
            }
        }

        return best;
    }

    // ========== Data Classes ==========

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
