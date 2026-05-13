package org.jeecg.modules.freight.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.freight.collection.CrawlerRegistry;
import org.jeecg.modules.freight.collection.CrawlerRetryPolicy;
import org.jeecg.modules.freight.collection.IndexCrawler;
import org.jeecg.modules.freight.collection.IndexDataValidator;
import org.jeecg.modules.freight.collection.ManualCollector;
import org.jeecg.modules.freight.entity.FreightCollectionConfig;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.mapper.FreightCollectionConfigMapper;
import org.jeecg.modules.freight.service.IFreightCollectionService;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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

    @Autowired
    private CrawlerRegistry crawlerRegistry;

    @Autowired
    private CrawlerRetryPolicy retryPolicy;

    @Autowired
    private IndexDataValidator validator;

    @Autowired
    private IFreightIndexService freightIndexService;

    @Override
    public void runDailyCollection() {
        List<FreightCollectionConfig> configs = configMapper.selectEnabled();
        for (FreightCollectionConfig config : configs) {
            IndexCrawler crawler = findCollector(config.getIndexName());
            boolean success = false;
            try {
                crawler.fetchLatest();
                success = true;
            } catch (Exception e) {
                log.error("每日采集失败: {}", config.getIndexName(), e);
            }
            updateCollectStatus(config, success);
        }
    }

    @Override
    public Result<String> triggerCollection(String indexName) {
        log.info("手动触发采集: {}", indexName);
        try {
            IndexCrawler crawler = crawlerRegistry.getCrawler(indexName);
            List<FreightIndex> data = retryPolicy.executeWithRetry(crawler);
            validator.validate(data, indexName);

            int saved = 0;
            for (FreightIndex item : data) {
                if (freightIndexService.saveIfNotExists(item)) {
                    saved++;
                }
            }

            // 更新配置状态
            FreightCollectionConfig config = configMapper.selectByIndexName(indexName);
            if (config != null) {
                config.setLastCollectTime(new Date());
                config.setLastCollectStatus(saved > 0 ? "SUCCESS" : "FAIL");
                configMapper.updateById(config);
            }

            String msg = String.format("%s 采集完成: 获取 %d 条, 新增 %d 条", indexName, data.size(), saved);
            log.info(msg);
            return Result.OK(msg);
        } catch (Exception e) {
            log.error("手动采集失败: {}", indexName, e);

            // 更新配置状态为失败
            FreightCollectionConfig config = configMapper.selectByIndexName(indexName);
            if (config != null) {
                config.setLastCollectTime(new Date());
                config.setLastCollectStatus("FAIL");
                configMapper.updateById(config);
            }

            return Result.error("采集失败: " + e.getMessage());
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
