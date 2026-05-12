package org.jeecg.modules.freight.collection.impl;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.LoadState;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.collection.IndexCrawler;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.jeecg.modules.freight.service.IFreightIndexRouteMappingService;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
@Component
public class NcfiCrawler implements IndexCrawler {

    private static final String NCFI_URL = "http://www.msri.cn/#/ncfi/ncfisearch";

    @Autowired
    private IFreightIndexService freightIndexService;

    @Autowired
    private IFreightIndexRouteMappingService routeMappingService;

    @Override
    public String getIndexName() {
        return "NCFI";
    }

    @Override
    public List<FreightIndex> fetchLatest() {
        List<FreightIndex> result = new ArrayList<>();
        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));
            Page page = browser.newPage();

            List<String> apiResponses = new ArrayList<>();
            page.onResponse(response -> {
                if (response.url().contains("ncfi") && response.url().contains("api")) {
                    try {
                        apiResponses.add(response.text());
                    } catch (Exception e) {
                        log.warn("NCFI 响应读取失败: {}", e.getMessage());
                    }
                }
            });

            page.navigate(NCFI_URL);
            page.waitForLoadState(LoadState.NETWORKIDLE);
            page.waitForTimeout(3000);

            log.info("NCFI API 响应数量: {}", apiResponses.size());
            for (String json : apiResponses) {
                log.debug("NCFI API 响应: {}", json.substring(0, Math.min(200, json.length())));
                // TODO: 根据实际捕获的 NCFI API 响应格式解析 JSON
            }

            browser.close();
        } catch (Exception e) {
            log.error("NCFI 采集失败: {}", e.getMessage(), e);
        }
        return result;
    }

    @Override
    public List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate) {
        log.warn("NCFI fetchHistory 暂未实现");
        return Collections.emptyList();
    }

    @Override
    public List<FreightIndexRouteMapping> getRoutes() {
        return Collections.emptyList();
    }

    @Override
    public boolean isUpdated() {
        return false;
    }
}
