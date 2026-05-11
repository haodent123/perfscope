package org.jeecg.modules.freight.collection;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Slf4j
@Component
public class ManualCollector implements FreightCollector {

    @Override
    public String getIndexName() {
        return "MANUAL";
    }

    @Override
    public boolean collect(LocalDate date) {
        log.info("ManualCollector: 手工采集模式，请通过 Excel 导入或手工录入数据。日期: {}", date);
        return true;
    }
}
