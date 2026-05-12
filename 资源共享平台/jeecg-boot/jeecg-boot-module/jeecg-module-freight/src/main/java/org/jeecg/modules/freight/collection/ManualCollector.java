package org.jeecg.modules.freight.collection;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

@Slf4j
@Component
public class ManualCollector implements IndexCrawler {

    @Override
    public String getIndexName() {
        return "MANUAL";
    }

    @Override
    public List<FreightIndex> fetchLatest() {
        log.info("ManualCollector: 手工采集模式，请通过 Excel 导入或手工录入数据");
        return Collections.emptyList();
    }

    @Override
    public List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate) {
        return Collections.emptyList();
    }

    @Override
    public List<FreightIndexRouteMapping> getRoutes() {
        return Collections.emptyList();
    }

    @Override
    public boolean isUpdated() {
        return true;
    }
}
