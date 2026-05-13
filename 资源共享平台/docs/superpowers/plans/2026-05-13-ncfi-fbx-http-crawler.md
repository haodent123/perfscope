# NCFI/FBX HTTP 爬虫实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 `NcfiCrawler` 和 `FbxCrawler` 从 Playwright 浏览器自动化重构为纯 HTTP (`RestTemplate`) 采集，补全 JSON 解析逻辑。

**Architecture:** 两个爬虫统一使用 Spring 注入的 `RestTemplate` 调用外部 API，解析 JSON 响应后通过 `routeMappingService` 映射航线，构造 `FreightIndex` 实体列表返回。FBX 增加内存 Token 缓存避免重复登录。

**Tech Stack:** Spring Boot 3.5.5, RestTemplate, Fastjson (JSONObject), Lombok

---

## 文件清单

| 文件 | 操作 | 说明 |
|------|------|------|
| `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/NcfiCrawler.java` | 重写 | 移除 Playwright，改用 RestTemplate HTTP |
| `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/FbxCrawler.java` | 重写 | 移除 Playwright，改用 RestTemplate HTTP + Token 缓存 |

---

## Task 1: 重构 NcfiCrawler 为 HTTP 采集

**Files:**
- Modify: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/NcfiCrawler.java`

**前置知识:**
- NCFI 航线列表接口: `GET http://www.msri.cn/api/ncfi/names`
- NCFI 数据接口: `POST http://www.msri.cn/api/ncfi/line` (Content-Type: multipart/form-data)
- 请求参数: `name[]` 为多值参数（如 `name[]=综合指数&name[]=欧洲`），`startDate`/`endDate` 可选
- 响应格式见设计文档 `docs/superpowers/specs/2026-05-13-ncfi-fbx-http-crawler-design.md`
- `routeMappingService.getByIndexAndCode("NCFI", name)` 将中文航线名映射到系统代码
- 参考 `CcfiCrawler` 构造 `FreightIndex` 的方式

- [ ] **Step 1: 重写 NcfiCrawler 类**

```java
package org.jeecg.modules.freight.collection.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.collection.IndexCrawler;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.jeecg.modules.freight.service.IFreightIndexRouteMappingService;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Component
public class NcfiCrawler implements IndexCrawler {

    private static final String NAMES_URL = "http://www.msri.cn/api/ncfi/names";
    private static final String DATA_URL = "http://www.msri.cn/api/ncfi/line";
    private static final String TRANSPORT_TYPE = "CONTAINER";

    @Autowired
    private RestTemplate restTemplate;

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
        try {
            // 1. 获取航线列表
            List<String> routeNames = fetchRouteNames();
            if (routeNames.isEmpty()) {
                log.warn("NCFI 航线列表为空");
                return result;
            }

            // 2. 获取指数数据（不传日期，取全部，然后按最新日期过滤）
            List<FreightIndex> allData = fetchData(routeNames, null, null);
            if (allData.isEmpty()) {
                return result;
            }

            // 3. 取最新日期那一期
            Date latestDate = allData.stream()
                .map(FreightIndex::getIndexDate)
                .filter(Objects::nonNull)
                .max(Date::compareTo)
                .orElse(null);

            if (latestDate == null) {
                log.warn("NCFI 未解析到有效日期");
                return result;
            }

            for (FreightIndex item : allData) {
                if (item.getIndexDate() != null && item.getIndexDate().equals(latestDate)) {
                    result.add(item);
                }
            }

            log.info("NCFI 采集完成: {} 条, 日期: {}", result.size(),
                new java.text.SimpleDateFormat("yyyy-MM-dd").format(latestDate));
        } catch (Exception e) {
            log.error("NCFI 采集失败: {}", e.getMessage(), e);
        }
        return result;
    }

    private List<String> fetchRouteNames() {
        List<String> names = new ArrayList<>();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Referer", "http://www.msri.cn/");
            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(
                NAMES_URL, HttpMethod.GET, entity, String.class);

            if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
                log.warn("NCFI 航线列表请求失败: {}", response.getStatusCode());
                return names;
            }

            JSONObject json = JSON.parseObject(response.getBody());
            if (json.getIntValue("code") != 200) {
                log.warn("NCFI 航线列表响应异常: {}", json.getString("msg"));
                return names;
            }

            JSONArray data = json.getJSONArray("data");
            for (int i = 0; i < data.size(); i++) {
                JSONObject item = data.getJSONObject(i);
                names.add(item.getString("name"));
            }
        } catch (Exception e) {
            log.error("NCFI 获取航线列表失败: {}", e.getMessage(), e);
        }
        return names;
    }

    private List<FreightIndex> fetchData(List<String> routeNames, String startDate, String endDate) {
        List<FreightIndex> result = new ArrayList<>();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.set("Referer", "http://www.msri.cn/");

            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            for (String name : routeNames) {
                params.add("name[]", name);
            }
            if (startDate != null) {
                params.add("startDate", startDate);
            }
            if (endDate != null) {
                params.add("endDate", endDate);
            }

            HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(params, headers);
            ResponseEntity<String> response = restTemplate.exchange(
                DATA_URL, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
                log.warn("NCFI 数据请求失败: {}", response.getStatusCode());
                return result;
            }

            JSONObject json = JSON.parseObject(response.getBody());
            if (json.getIntValue("code") != 200) {
                log.warn("NCFI 数据响应异常: {}", json.getString("msg"));
                return result;
            }

            JSONArray data = json.getJSONArray("data");
            for (int i = 0; i < data.size(); i++) {
                JSONObject routeObj = data.getJSONObject(i);
                String routeName = routeObj.getString("name");
                FreightIndexRouteMapping mapping = routeMappingService.getByIndexAndCode("NCFI", routeName);
                if (mapping == null) {
                    log.warn("NCFI 映射未找到: {}", routeName);
                    continue;
                }

                JSONArray detail = routeObj.getJSONArray("detail");
                for (int j = 0; j < detail.size(); j++) {
                    JSONObject point = detail.getJSONObject(j);
                    String dateStr = point.getString("date");
                    String valueStr = point.getString("value");
                    String rangeStr = point.getString("range");

                    if (valueStr == null || valueStr.isEmpty()) {
                        continue;
                    }

                    FreightIndex entity = new FreightIndex();
                    entity.setIndexName("NCFI");
                    entity.setIndexCode(mapping.getSystemRouteCode());
                    entity.setRouteCode(mapping.getSystemRouteCode());
                    entity.setPortFrom(mapping.getPortFrom());
                    entity.setPortTo(mapping.getPortTo());
                    entity.setAreaFrom(mapping.getAreaFrom());
                    entity.setAreaTo(mapping.getAreaTo());
                    entity.setUnit(mapping.getUnit());
                    entity.setTransportType(TRANSPORT_TYPE);
                    entity.setDataSource("宁波航运交易所");
                    entity.setRemark("环比涨跌: " + rangeStr + "%");

                    try {
                        LocalDate ld = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
                        entity.setIndexDate(Date.from(ld.atStartOfDay(ZoneId.systemDefault()).toInstant()));
                    } catch (Exception e) {
                        log.warn("NCFI 日期解析失败: {}", dateStr);
                        continue;
                    }

                    try {
                        entity.setIndexValue(new BigDecimal(valueStr));
                    } catch (Exception e) {
                        log.warn("NCFI 数值解析失败: {}", valueStr);
                        continue;
                    }

                    result.add(entity);
                }
            }
        } catch (Exception e) {
            log.error("NCFI 获取数据失败: {}", e.getMessage(), e);
        }
        return result;
    }

    @Override
    public List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate) {
        List<String> routeNames = fetchRouteNames();
        if (routeNames.isEmpty()) {
            return Collections.emptyList();
        }
        String start = fromDate != null ? fromDate.format(DateTimeFormatter.ISO_LOCAL_DATE) : null;
        String end = toDate != null ? toDate.format(DateTimeFormatter.ISO_LOCAL_DATE) : null;
        return fetchData(routeNames, start, end);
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
```

- [ ] **Step 2: 编译验证 NcfiCrawler**

Run:
```bash
cd jeecg-boot && mvn compile -pl jeecg-module-freight -am
```
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/NcfiCrawler.java
git commit -m "$(cat <<'EOF'
refactor(ncfi): replace Playwright with RestTemplate HTTP crawler

- GET /api/ncfi/names for route list
- POST /api/ncfi/line for index data (multipart/form-data)
- Parse JSON with Fastjson, map routes via routeMappingService
- Filter latest date for fetchLatest(), support date range for fetchHistory()

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>
EOF
)"
```

---

## Task 2: 重构 FbxCrawler 为 HTTP 采集

**Files:**
- Modify: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/FbxCrawler.java`

**前置知识:**
- FBX 登录接口: `POST https://app.terminal.freightos.com/api/v1/users/login`
  - Body: `{"email":"...","password":"...","ipAddress":"58.221.162.162"}`
  - Response: `{"token":"eyJhbGciOiJIUzI1Ni..."}`
- FBX 数据接口: `GET https://app.terminal.freightos.com/api/v1/fbx/data`
  - Headers: `authorization: Bearer {token}`
  - Params: `tickers=FBX01,FBX03,FBX11,FBX13&version=weekly&from_date=...&to_date=...`
- Token 缓存: 内存缓存 30 分钟（`AtomicReference<String>` + 过期时间戳）
- `routeMappingService.getByIndexAndCode("FBX", ticker)` 将 `FBX01` 等映射到系统代码
- `fetchLatest()` 获取最近 12 周数据，取最新一期

- [ ] **Step 1: 重写 FbxCrawler 类**

```java
package org.jeecg.modules.freight.collection.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.collection.IndexCrawler;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.jeecg.modules.freight.service.IFreightIndexRouteMappingService;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Component
public class FbxCrawler implements IndexCrawler {

    private static final String LOGIN_URL = "https://app.terminal.freightos.com/api/v1/users/login";
    private static final String DATA_URL = "https://app.terminal.freightos.com/api/v1/fbx/data";
    private static final String TRANSPORT_TYPE = "CONTAINER";
    private static final String TICKERS = "FBX01,FBX03,FBX11,FBX13";
    private static final long TOKEN_CACHE_MS = 30 * 60 * 1000; // 30 分钟

    @Value("${freight.fbx.email:}")
    private String fbxEmail;

    @Value("${freight.fbx.password:}")
    private String fbxPassword;

    private final AtomicReference<String> cachedToken = new AtomicReference<>();
    private volatile long tokenExpireTime = 0;

    @Autowired
    private RestTemplate restTemplate;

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
        // 获取最近 12 周的数据，然后取最新一期
        LocalDate toDate = LocalDate.now();
        LocalDate fromDate = toDate.minusWeeks(12);
        List<FreightIndex> allData = fetchData(fromDate, toDate);

        if (allData.isEmpty()) {
            return Collections.emptyList();
        }

        // 取最新日期那一期
        Date latestDate = allData.stream()
            .map(FreightIndex::getIndexDate)
            .filter(Objects::nonNull)
            .max(Date::compareTo)
            .orElse(null);

        if (latestDate == null) {
            log.warn("FBX 未解析到有效日期");
            return Collections.emptyList();
        }

        List<FreightIndex> result = new ArrayList<>();
        for (FreightIndex item : allData) {
            if (item.getIndexDate() != null && item.getIndexDate().equals(latestDate)) {
                result.add(item);
            }
        }

        log.info("FBX 采集完成: {} 条, 日期: {}", result.size(),
            new java.text.SimpleDateFormat("yyyy-MM-dd").format(latestDate));
        return result;
    }

    private List<FreightIndex> fetchData(LocalDate fromDate, LocalDate toDate) {
        List<FreightIndex> result = new ArrayList<>();
        try {
            String token = getToken();
            if (token == null || token.isEmpty()) {
                log.error("FBX Token 获取失败");
                return result;
            }

            String fromStr = fromDate.format(DateTimeFormatter.ISO_LOCAL_DATE);
            String toStr = toDate.format(DateTimeFormatter.ISO_LOCAL_DATE);

            String url = UriComponentsBuilder.fromHttpUrl(DATA_URL)
                .queryParam("tickers", TICKERS)
                .queryParam("version", "weekly")
                .queryParam("from_date", fromStr)
                .queryParam("to_date", toStr)
                .queryParam("is_year_over_year", "False")
                .toUriString();

            HttpHeaders headers = new HttpHeaders();
            headers.set("authorization", "Bearer " + token);
            HttpEntity<String> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(
                url, HttpMethod.GET, entity, String.class);

            if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
                log.warn("FBX 数据请求失败: {}", response.getStatusCode());
                return result;
            }

            JSONObject json = JSON.parseObject(response.getBody());
            JSONArray indexPoints = json.getJSONArray("indexPoints");
            if (indexPoints == null) {
                log.warn("FBX 响应中无 indexPoints 数据");
                return result;
            }

            for (int i = 0; i < indexPoints.size(); i++) {
                JSONObject point = indexPoints.getJSONObject(i);
                String ticker = point.getString("ticker");
                String dateStr = point.getString("indexDate");
                String valueStr = point.getString("value");

                if (ticker == null || valueStr == null || valueStr.isEmpty()) {
                    continue;
                }

                FreightIndexRouteMapping mapping = routeMappingService.getByIndexAndCode("FBX", ticker);
                if (mapping == null) {
                    log.warn("FBX 映射未找到: {}", ticker);
                    continue;
                }

                FreightIndex entity = new FreightIndex();
                entity.setIndexName("FBX");
                entity.setIndexCode(mapping.getSystemRouteCode());
                entity.setRouteCode(mapping.getSystemRouteCode());
                entity.setPortFrom(mapping.getPortFrom());
                entity.setPortTo(mapping.getPortTo());
                entity.setAreaFrom(mapping.getAreaFrom());
                entity.setAreaTo(mapping.getAreaTo());
                entity.setUnit(mapping.getUnit());
                entity.setTransportType(TRANSPORT_TYPE);
                entity.setDataSource("Freightos");

                try {
                    LocalDate ld = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
                    entity.setIndexDate(Date.from(ld.atStartOfDay(ZoneId.systemDefault()).toInstant()));
                } catch (Exception e) {
                    log.warn("FBX 日期解析失败: {}", dateStr);
                    continue;
                }

                try {
                    entity.setIndexValue(new BigDecimal(valueStr));
                } catch (Exception e) {
                    log.warn("FBX 数值解析失败: {}", valueStr);
                    continue;
                }

                result.add(entity);
            }
        } catch (Exception e) {
            log.error("FBX 获取数据失败: {}", e.getMessage(), e);
        }
        return result;
    }

    private String getToken() {
        // 检查缓存
        String cached = cachedToken.get();
        if (cached != null && !cached.isEmpty() && System.currentTimeMillis() < tokenExpireTime) {
            log.debug("FBX 使用缓存 Token");
            return cached;
        }

        try {
            JSONObject body = new JSONObject();
            body.put("email", fbxEmail);
            body.put("password", fbxPassword);
            body.put("ipAddress", "58.221.162.162");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> entity = new HttpEntity<>(body.toJSONString(), headers);

            ResponseEntity<String> response = restTemplate.exchange(
                LOGIN_URL, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
                log.error("FBX 登录失败: {}", response.getStatusCode());
                return null;
            }

            JSONObject json = JSON.parseObject(response.getBody());
            String token = json.getString("token");
            if (token == null || token.isEmpty()) {
                log.error("FBX 登录响应中无 token");
                return null;
            }

            cachedToken.set(token);
            tokenExpireTime = System.currentTimeMillis() + TOKEN_CACHE_MS;
            log.info("FBX Token 获取成功，缓存 30 分钟");
            return token;
        } catch (Exception e) {
            log.error("FBX 登录异常: {}", e.getMessage(), e);
            return null;
        }
    }

    @Override
    public List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null || toDate == null) {
            return Collections.emptyList();
        }
        return fetchData(fromDate, toDate);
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
```

- [ ] **Step 2: 编译验证 FbxCrawler**

Run:
```bash
cd jeecg-boot && mvn compile -pl jeecg-module-freight -am
```
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/collection/impl/FbxCrawler.java
git commit -m "$(cat <<'EOF'
refactor(fbx): replace Playwright with RestTemplate HTTP crawler

- POST /api/v1/users/login to get JWT token
- GET /api/v1/fbx/data with Bearer token for index data
- Token cached in memory for 30 minutes
- Parse JSON with Fastjson, map tickers via routeMappingService

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>
EOF
)"
```

---

## Task 3: 验证与清理

- [ ] **Step 1: 全模块编译**

Run:
```bash
cd jeecg-boot && mvn compile -pl jeecg-module-freight -am
```
Expected: BUILD SUCCESS

- [ ] **Step 2: 确认 Playwright 依赖保留（可选清理）**

当前 `pom.xml` 仍保留 `playwright` 依赖。如需清理，修改 `jeecg-boot/jeecg-boot-module/jeecg-module-freight/pom.xml`：
- 移除 `<dependency>` 中 `com.microsoft.playwright` 块
- 移除 `<build>/<plugins>` 中 `exec-maven-plugin` 块

**注意**: 如后续仍有 Playwright 需求则保留。本计划默认保留依赖，仅重写爬虫实现。

---

## Self-Review Checklist

1. **Spec coverage:**
   - NCFI HTTP GET names API ✓ (Task 1, fetchRouteNames)
   - NCFI HTTP POST line API with FormData ✓ (Task 1, fetchData)
   - NCFI JSON parse (name/detail/date/value/range) ✓ (Task 1, fetchData)
   - NCFI route mapping ✓ (Task 1, routeMappingService.getByIndexAndCode)
   - NCFI fetchLatest filter latest date ✓ (Task 1, fetchLatest)
   - NCFI fetchHistory with date range ✓ (Task 1, fetchHistory)
   - FBX HTTP POST login API ✓ (Task 2, getToken)
   - FBX HTTP GET data API with Bearer token ✓ (Task 2, fetchData)
   - FBX Token cache 30min ✓ (Task 2, TOKEN_CACHE_MS + AtomicReference)
   - FBX JSON parse (indexPoints/ticker/indexDate/value) ✓ (Task 2, fetchData)
   - FBX route mapping ✓ (Task 2, routeMappingService.getByIndexAndCode)
   - FBX fetchLatest with 12-week range ✓ (Task 2, fetchLatest)
   - FBX fetchHistory with date range ✓ (Task 2, fetchHistory)
   - Exception handling (log + return empty list) ✓ (both tasks)
   - No placeholders/TODO ✓

2. **Type consistency:**
   - `RestTemplate` bean injection ✓ (matches existing `RestTemplateConfig`)
   - `FreightIndex` field names match entity ✓
   - `routeMappingService.getByIndexAndCode` signature ✓
   - Fastjson `JSON/JSONObject/JSONArray` usage consistent with project ✓

3. **Gaps:** None.
