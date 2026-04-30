package org.jeecg.modules.loadcalc.algorithm;

import com.github.skjolber.packing.api.Container;
import com.github.skjolber.packing.api.ContainerItem;
import org.jeecg.modules.loadcalc.entity.Equipment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class EquipmentToContainerMapper {

    public List<ContainerItem> map(List<Equipment> equipments) {
        List<ContainerItem> containerItems = new ArrayList<>();

        if (equipments == null) {
            return containerItems;
        }

        for (Equipment eq : equipments) {
            Double length = eq.getEffectiveLength() != null ? eq.getEffectiveLength() : eq.getLength();
            Double width = eq.getEffectiveWidth() != null ? eq.getEffectiveWidth() : eq.getWidth();
            Double height = eq.getEffectiveHeight() != null ? eq.getEffectiveHeight() : eq.getHeight();

            if (length == null || width == null || height == null) {
                continue;
            }

            int l = (int) Math.round(length);
            int w = (int) Math.round(width);
            int h = (int) Math.round(height);

            double maxPayload = eq.getMaxPayload() != null ? eq.getMaxPayload() : Double.MAX_VALUE;
            int maxLoadWeight = maxPayload >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.round(maxPayload);

            double taraWeight = eq.getTaraWeight() != null ? eq.getTaraWeight() : 0.0;
            int emptyWeight = (int) Math.round(taraWeight);

            Container container = Container.newBuilder()
                    .withId(eq.getId())
                    .withDescription(eq.getName())
                    .withSize(l, w, h)
                    .withMaxLoadWeight(maxLoadWeight)
                    .withEmptyWeight(emptyWeight)
                    .build();

            containerItems.add(new ContainerItem(container, 1));
        }

        return containerItems;
    }
}
