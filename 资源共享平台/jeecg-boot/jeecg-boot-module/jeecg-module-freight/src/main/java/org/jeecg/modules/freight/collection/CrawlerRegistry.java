package org.jeecg.modules.freight.collection;

import org.jeecg.common.exception.JeecgBootException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CrawlerRegistry {

    @Autowired
    private List<IndexCrawler> crawlers;

    public IndexCrawler getCrawler(String indexName) {
        return crawlers.stream()
            .filter(c -> c.getIndexName().equalsIgnoreCase(indexName))
            .findFirst()
            .orElseThrow(() -> new JeecgBootException("未找到采集器: " + indexName));
    }

    public List<IndexCrawler> getAll() {
        return crawlers;
    }
}
