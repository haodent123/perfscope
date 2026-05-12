package org.jeecg.modules.freight.collection;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Slf4j
@Component
public class CrawlerRetryPolicy {

    public List<FreightIndex> executeWithRetry(IndexCrawler crawler) {
        return executeWithRetry(crawler, 3);
    }

    public List<FreightIndex> executeWithRetry(IndexCrawler crawler, int maxRetries) {
        for (int i = 0; i < maxRetries; i++) {
            try {
                List<FreightIndex> result = crawler.fetchLatest();
                log.info("{} 采集成功，重试次数: {}/{}，获取 {} 条", crawler.getIndexName(), i, maxRetries, result.size());
                return result;
            } catch (Exception e) {
                log.warn("{} 采集失败 (第 {} 次): {}", crawler.getIndexName(), i + 1, e.getMessage());
                if (i < maxRetries - 1) {
                    long sleepMs = (long) Math.pow(2, i) * 1000;
                    log.info("{} 将在 {}ms 后重试", crawler.getIndexName(), sleepMs);
                    try {
                        Thread.sleep(sleepMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        log.error("{} 采集最终失败，已重试 {} 次", crawler.getIndexName(), maxRetries);
        return Collections.emptyList();
    }
}
