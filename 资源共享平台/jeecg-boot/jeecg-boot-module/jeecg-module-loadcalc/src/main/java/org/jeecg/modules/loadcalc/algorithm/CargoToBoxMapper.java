package org.jeecg.modules.loadcalc.algorithm;

import com.github.skjolber.packing.api.Box;
import com.github.skjolber.packing.api.BoxItem;
import org.jeecg.modules.loadcalc.entity.Cargo;
import org.jeecg.modules.loadcalc.entity.PackingRule;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class CargoToBoxMapper {

    public List<BoxItem> map(List<Cargo> cargos, List<PackingRule> rules) {
        if (cargos == null || cargos.isEmpty()) {
            return new ArrayList<>();
        }

        Map<String, PackingRule> ruleMap = rules != null
                ? rules.stream().collect(Collectors.toMap(PackingRule::getCargoId, r -> r, (a, b) -> a))
                : Map.of();

        List<BoxItem> boxItems = new ArrayList<>();

        for (Cargo cargo : cargos) {
            if (Boolean.FALSE.equals(cargo.getIncludeInLoading())) {
                continue;
            }

            PackingRule rule = ruleMap.get(cargo.getId());
            if (rule != null && Boolean.FALSE.equals(rule.getIncludeInLoading())) {
                continue;
            }

            Integer quantity = cargo.getQuantity();
            if (quantity == null || quantity <= 0) {
                continue;
            }

            Double length = cargo.getLength();
            Double width = cargo.getWidth();
            Double height = cargo.getHeight();
            Double weightPerPiece = cargo.getWeightPerPiece();

            if (length == null || width == null || height == null || weightPerPiece == null) {
                continue;
            }

            int l = (int) Math.round(length);
            int w = (int) Math.round(width);
            int h = (int) Math.round(height);
            int weight = (int) Math.round(weightPerPiece);

            for (int i = 1; i <= quantity; i++) {
                String pieceId = cargo.getId() + "#" + i;
                Box box = Box.newBuilder()
                        .withId(pieceId)
                        .withDescription(cargo.getName())
                        .withSize(l, w, h)
                        .withWeight(weight)
                        .withRotate3D()
                        .build();

                boxItems.add(new BoxItem(box, 1));
            }
        }

        return boxItems;
    }
}
