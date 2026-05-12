package org.jeecg.modules.freight.collection.impl;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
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
public class FbxCrawler implements IndexCrawler {

    private static final String FBX_URL = "https://app.terminal.freightos.com/fbx";
    private static final String FBX_EMAIL = "haodent@outlook.com";
    private static final String FBX_PASSWORD = "Wl407408";

    @Autowired
    private IFreightIndexService freightIndexService;

    @Autowired
    private IFreightIndexRouteMappingService routeMappingService;

    @Override
    public String getIndexName() {
        return "FBX";
    }

    @Override
    public List<FreightIndex> fetchLatest() {
        List<FreightIndex> result = new ArrayList<>();
        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));
            Page page = browser.newPage();

            // 1. 访问 FBX 页面
            page.navigate(FBX_URL);
            page.waitForLoadState(LoadState.NETWORKIDLE);

            // 2. 登录
            page.fill("input[type='email']", FBX_EMAIL);
            page.fill("input[type='password']", FBX_PASSWORD);
            page.click("button[type='submit']");
            page.waitForLoadState(LoadState.NETWORKIDLE);
            page.waitForTimeout(3000);

            // 3. 拦截 API 响应
            List<String> apiResponses = new ArrayList<>();
            page.onResponse(response -> {
                if (response.url().contains("fbx") && response.url().contains("data")) {
                    try {
                        apiResponses.add(response.text());
                    } catch (Exception e) {
                        log.warn("FBX 响应读取失败: {}", e.getMessage());
                    }
                }
            });

            // 触发数据加载
            page.waitForTimeout(5000);

            log.info("FBX API 响应数量: {}", apiResponses.size());
            for (String json : apiResponses) {
                log.debug("FBX API 响应: {}", json.substring(0, Math.min(200, json.length())));
                // TODO: 根据实际捕获的 FBX API 响应格式解析 JSON
            }

            browser.close();
        } catch (Exception e) {
            log.error("FBX 采集失败: {}", e.getMessage(), e);
        }
        return result;
    }

    @Override
    public List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate) {
        log.warn("FBX fetchHistory 暂未实现");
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
