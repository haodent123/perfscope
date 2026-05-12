package org.jeecg.modules.freight.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.collection.IndexCrawler;
import org.jeecg.modules.freight.collection.ManualCollector;
import org.jeecg.modules.freight.entity.FreightCollectionConfig;
import org.jeecg.modules.freight.mapper.FreightCollectionConfigMapper;
import org.jeecg.modules.freight.service.IFreightCollectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
public class FreightCollectionServiceImpl implements IFreightCollectionService {

    @Autowired
    private List<IndexCrawler> crawlers;

    @Autowired
    private FreightCollectionConfigMapper configMapper;

    @Autowired
    private ManualCollector manualCollector;

    @Override
    public void runDailyCollection() {
        List<FreightCollectionConfig> configs = configMapper.selectEnabled();
        for (FreightCollectionConfig config : configs) {
            IndexCrawler crawler = findCollector(config.getIndexName());
            boolean success = !crawler.fetchLatest().isEmpty();
            updateCollectStatus(config, success);
        }
    }

    private IndexCrawler findCollector(String indexName) {
        return crawlers.stream()
            .filter(c -> c.getIndexName().equalsIgnoreCase(indexName))
            .findFirst()
            .orElse(manualCollector);
    }

    private void updateCollectStatus(FreightCollectionConfig config, boolean success) {
        config.setLastCollectTime(new Date());
        config.setLastCollectStatus(success ? "SUCCESS" : "FAIL");
        configMapper.updateById(config);
    }
}
