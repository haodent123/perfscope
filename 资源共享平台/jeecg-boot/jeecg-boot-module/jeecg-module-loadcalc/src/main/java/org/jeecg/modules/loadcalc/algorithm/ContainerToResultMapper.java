package org.jeecg.modules.loadcalc.algorithm;

import com.github.skjolber.packing.api.Container;
import com.github.skjolber.packing.api.Placement;
import com.github.skjolber.packing.api.Stack;
import org.jeecg.modules.loadcalc.entity.Equipment;
import org.jeecg.modules.loadcalc.entity.LoadingResult;
import org.jeecg.modules.loadcalc.entity.PlacedCargo;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class ContainerToResultMapper {

    public LoadingResult map(Container container, Equipment equipment, int containerIndex, Map<String, String> cargoColorMap) {
        List<PlacedCargo> placedCargos = new ArrayList<>();

        Stack stack = container.getStack();
        if (stack != null && stack.getPlacements() != null) {
            for (Placement placement : stack.getPlacements()) {
                String boxId = placement.getBox().getId();
                String cargoId;
                int pieceNo;

                int hashIndex = boxId.lastIndexOf('#');
                if (hashIndex >= 0 && hashIndex < boxId.length() - 1) {
                    cargoId = boxId.substring(0, hashIndex);
                    pieceNo = Integer.parseInt(boxId.substring(hashIndex + 1));
                } else {
                    cargoId = boxId;
                    pieceNo = 0;
                }

                String cargoName = placement.getBox().getDescription();

                double posX = placement.getAbsoluteX();
                double posY = placement.getAbsoluteY();
                double posZ = placement.getAbsoluteZ();

                int dx = placement.getStackValue().getDx();
                int dy = placement.getStackValue().getDy();
                int dz = placement.getStackValue().getDz();

                double weight = placement.getBox().getWeight();

                PlacedCargo pc = PlacedCargo.builder()
                        .cargoId(cargoId)
                        .cargoName(cargoName)
                        .pieceNo(pieceNo)
                        .posX(posX)
                        .posY(posY)
                        .posZ(posZ)
                        .length((double) dx)
                        .width((double) dy)
                        .height((double) dz)
                        .weight(weight)
                        .color(cargoColorMap != null ? cargoColorMap.getOrDefault(cargoId, "#4A90D9") : "#4A90D9")
                        .build();

                placedCargos.add(pc);
            }
        }

        double totalWeightKg = placedCargos.stream()
                .mapToDouble(pc -> pc.getWeight() != null ? pc.getWeight() : 0.0)
                .sum();

        double totalVolumeCbm = placedCargos.stream()
                .mapToDouble(pc -> {
                    double l = pc.getLength() != null ? pc.getLength() : 0.0;
                    double w = pc.getWidth() != null ? pc.getWidth() : 0.0;
                    double h = pc.getHeight() != null ? pc.getHeight() : 0.0;
                    return (l * w * h) / 1_000_000.0;
                })
                .sum();

        double equipmentVolumeCbm = equipment.getVolumeCbm() != null ? equipment.getVolumeCbm() : 0.0;
        double equipmentMaxPayloadKg = equipment.getMaxPayload() != null ? equipment.getMaxPayload() : 0.0;

        double spaceUtilizationPct = equipmentVolumeCbm > 0
                ? (totalVolumeCbm / equipmentVolumeCbm) * 100.0
                : 0.0;

        double weightUtilizationPct = equipmentMaxPayloadKg > 0
                ? (totalWeightKg / equipmentMaxPayloadKg) * 100.0
                : 0.0;

        int totalPieces = placedCargos.size();

        LoadingResult result = LoadingResult.builder()
                .totalPieces(totalPieces)
                .totalWeightKg(totalWeightKg)
                .totalVolumeCbm(totalVolumeCbm)
                .spaceUtilizationPct(spaceUtilizationPct)
                .weightUtilizationPct(weightUtilizationPct)
                .equipmentVolumeCbm(equipmentVolumeCbm)
                .equipmentMaxPayloadKg(equipmentMaxPayloadKg)
                .isSuccess(totalPieces > 0)
                .message(totalPieces > 0 ? "Loading successful" : "No cargo placed")
                .equipmentId(equipment.getId())
                .equipmentName(equipment.getName())
                .containerIndex(containerIndex)
                .build();

        for (PlacedCargo pc : placedCargos) {
            result.addPlacedCargo(pc);
        }

        return result;
    }
}
