package org.jeecg.modules.loadcalc.algorithm;

import com.github.skjolber.packing.api.*;

import com.github.skjolber.packing.packer.bruteforce.BruteForcePackager;
import com.github.skjolber.packing.packer.laff.LargestAreaFitFirstPackager;
import org.jeecg.modules.loadcalc.entity.Calculation;
import org.jeecg.modules.loadcalc.entity.Cargo;
import org.jeecg.modules.loadcalc.entity.Equipment;
import org.jeecg.modules.loadcalc.entity.LoadingResult;
import org.jeecg.modules.loadcalc.entity.PackingRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class SkjolberLoadingAdapter {

    private final CargoToBoxMapper cargoToBoxMapper;
    private final EquipmentToContainerMapper equipmentToContainerMapper;
    private final ContainerToResultMapper containerToResultMapper;

    public List<LoadingResult> calculateLoading(
            Calculation calc,
            List<Cargo> cargos,
            List<Equipment> equipments,
            List<PackingRule> rules) {

        // 1. 快速建立規則映射
        Map<String, PackingRule> ruleMap = rules != null
                ? rules.stream().collect(Collectors.toMap(PackingRule::getCargoId, r -> r, (a, b) -> a))
                : Map.of();

        // 2. 過濾需要裝載的貨物
        List<Cargo> filteredCargos = cargos.stream()
                .filter(c -> Boolean.TRUE.equals(c.getIncludeInLoading()))
                .filter(c -> {
                    PackingRule rule = ruleMap.get(c.getId());
                    return rule == null || Boolean.TRUE.equals(rule.getIncludeInLoading());
                })
                .toList();

        if (filteredCargos.isEmpty()) return new ArrayList<>();

        // 3. 轉換為 Skjolber 實體
        List<BoxItem> boxItems = cargoToBoxMapper.map(filteredCargos, rules);
        List<ContainerItem> containerItems = equipmentToContainerMapper.map(equipments);

        // 4. 初始化啟發式算法 (LAFF 是單箱填充最推薦的平衡算法)
        Packager packager = LargestAreaFitFirstPackager.newBuilder()
                .build();

        // 5. 執行裝箱
        // 注意：不再需要手動 while 循環。skjolber 會在指定的 containerItems 內，
        // 盡可能地填入 boxItems。如果裝不下，result.isSuccess() 會是 false，
        // 但 result.getContainers() 裡面依然會包含已經裝入的貨物。
        PackagerResult result = packager.newResultBuilder()
                .withContainerItems(containerItems)
                .withBoxItems(boxItems)
                .build();

        if (result == null || result.getContainers() == null || result.getContainers().isEmpty()) {
            log.warn("Skjolber: No valid packing solution found.");
            return new ArrayList<>();
        }

        // 6. 處理結果
        log.debug("Packing finished. Algorithm: {}, Duration: {}ms, Containers used: {}",
                packager.getClass().getSimpleName(),
                result.getDuration(),
                result.getContainers().size());

        List<LoadingResult> loadingResults = new ArrayList<>();
        Map<String, Equipment> equipmentMap = equipments.stream()
                .collect(Collectors.toMap(Equipment::getId, e -> e));
        Map<String, String> cargoColorMap = filteredCargos.stream()
                .collect(Collectors.toMap(Cargo::getId, c -> c.getColor() != null ? c.getColor() : "#4A90D9", (a, b) -> a));

        List<Container> containers = result.getContainers();
        for (int i = 0; i < containers.size(); i++) {
            Container container = containers.get(i);
            // 如果你的需求是「只裝一個箱子」，這裡可以加一個判斷 i == 0 則 break

            Equipment equipment = equipmentMap.get(container.getId());
            if (equipment != null) {
                LoadingResult loadingResult = containerToResultMapper.map(container, equipment, i, cargoColorMap);
                loadingResults.add(loadingResult);
            }
        }

        return loadingResults;
    }


}
