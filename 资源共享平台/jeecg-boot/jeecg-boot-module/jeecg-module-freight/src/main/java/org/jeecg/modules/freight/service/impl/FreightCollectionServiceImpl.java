package org.jeecg.modules.freight.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.collection.FreightCollector;
import org.jeecg.modules.freight.collection.ManualCollector;
import org.jeecg.modules.freight.entity.FreightCollectionConfig;
import org.jeecg.modules.freight.mapper.FreightCollectionConfigMapper;
import org.jeecg.modules.freight.service.IFreightCollectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class FreightCollectionServiceImpl implements IFreightCollectionService {

    @Autowired
    private List<FreightCollector> collectors;

    @Autowired
    private FreightCollectionConfigMapper configMapper;

    @Override
    public void runDailyCollection() {
        List<FreightCollectionConfig> configs = configMapper.selectEnabled();
        for (FreightCollectionConfig config : configs) {
            FreightCollector collector = findCollector(config.getIndexName());
            boolean success = collector.collect(LocalDate.now());
            updateCollectStatus(config, success);
        }
    }

    private FreightCollector findCollector(String indexName) {
        return collectors.stream()
            .filter(c -> c.getIndexName().equalsIgnoreCase(indexName))
            .findFirst()
            .orElse(new ManualCollector());
    }

    private void updateCollectStatus(FreightCollectionConfig config, boolean success) {
        config.setLastCollectTime(java.sql.Timestamp.valueOf(LocalDateTime.now()));
        config.setLastCollectStatus(success ? "SUCCESS" : "FAIL");
        configMapper.updateById(config);
    }
}
