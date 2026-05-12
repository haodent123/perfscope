package org.jeecg.modules.freight.collection;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class IndexDataValidator {

    private static final Map<String, Integer> MIN_ROUTE_COUNT = Map.of(
        "CCFI", 12,
        "SCFI", 13,
        "NCFI", 21,
        "FBX", 12
    );

    public void validate(List<FreightIndex> data, String indexName) {
        if (data.isEmpty()) return;

        int minRoutes = MIN_ROUTE_COUNT.getOrDefault(indexName, 0);
        int actualRoutes = (int) data.stream()
            .map(FreightIndex::getIndexCode)
            .distinct()
            .count();

        if (actualRoutes < minRoutes) {
            log.warn("{} 航线数不达标: 预期>={}, 实际={}", indexName, minRoutes, actualRoutes);
        }

        int abnormalCount = 0;
        for (FreightIndex item : data) {
            if (item.getIndexValue() == null || item.getIndexValue().compareTo(BigDecimal.ZERO) <= 0) {
                item.setRemark((item.getRemark() == null ? "" : item.getRemark() + "; ") + "异常值:" + item.getIndexValue());
                abnormalCount++;
            }
        }
        if (abnormalCount > 0) {
            log.warn("{} 发现 {} 条异常数值", indexName, abnormalCount);
        }
    }
}
