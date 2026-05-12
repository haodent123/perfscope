package org.jeecg.modules.freight.job;

import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.collection.CrawlerRegistry;
import org.jeecg.modules.freight.collection.CrawlerRetryPolicy;
import org.jeecg.modules.freight.collection.IndexCrawler;
import org.jeecg.modules.freight.collection.IndexDataValidator;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class FreightCollectionJob {

    @Autowired
    private CrawlerRegistry crawlerRegistry;

    @Autowired
    private IFreightIndexService freightIndexService;

    @Autowired
    private CrawlerRetryPolicy retryPolicy;

    @Autowired
    private IndexDataValidator validator;

    @XxlJob("ccfiCollection")
    public void ccfiCollection() {
        collect("CCFI");
    }

    @XxlJob("scfiCollection")
    public void scfiCollection() {
        collect("SCFI");
    }

    @XxlJob("ncfiCollection")
    public void ncfiCollection() {
        collect("NCFI");
    }

    @XxlJob("fbxCollection")
    public void fbxCollection() {
        collect("FBX");
    }

    @XxlJob("fullCollection")
    public void fullCollection() {
        String[] names = {"CCFI", "SCFI", "NCFI", "FBX"};
        StringBuilder summary = new StringBuilder();
        for (String name : names) {
            int saved = collect(name);
            summary.append(name).append(":").append(saved).append("条 ");
        }
        XxlJobHelper.handleSuccess(summary.toString().trim());
    }

    private int collect(String indexName) {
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
            XxlJobHelper.log("{}: 采集 {} 条，新增 {} 条", indexName, data.size(), saved);
            return saved;
        } catch (Exception e) {
            XxlJobHelper.log("{} 采集异常: {}", indexName, e.getMessage());
            log.error("{} 采集异常", indexName, e);
            return 0;
        }
    }
}
