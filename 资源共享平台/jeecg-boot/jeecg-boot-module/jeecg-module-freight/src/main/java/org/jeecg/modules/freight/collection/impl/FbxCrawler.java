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
    private static final long TOKEN_CACHE_MS = 30 * 60 * 1000;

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
        LocalDate toDate = LocalDate.now();
        LocalDate fromDate = toDate.minusWeeks(12);
        List<FreightIndex> allData = fetchData(fromDate, toDate);

        if (allData.isEmpty()) {
            return Collections.emptyList();
        }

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

                FreightIndex freightIndex = new FreightIndex();
                freightIndex.setIndexName("FBX");
                freightIndex.setIndexCode(mapping.getSystemRouteCode());
                freightIndex.setRouteCode(mapping.getSystemRouteCode());
                freightIndex.setPortFrom(mapping.getPortFrom());
                freightIndex.setPortTo(mapping.getPortTo());
                freightIndex.setAreaFrom(mapping.getAreaFrom());
                freightIndex.setAreaTo(mapping.getAreaTo());
                freightIndex.setUnit(mapping.getUnit());
                freightIndex.setTransportType(TRANSPORT_TYPE);
                freightIndex.setDataSource("Freightos");

                try {
                    LocalDate ld = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
                    freightIndex.setIndexDate(Date.from(ld.atStartOfDay(ZoneId.systemDefault()).toInstant()));
                } catch (Exception e) {
                    log.warn("FBX 日期解析失败: {}", dateStr);
                    continue;
                }

                try {
                    freightIndex.setIndexValue(new BigDecimal(valueStr));
                } catch (Exception e) {
                    log.warn("FBX 数值解析失败: {}", valueStr);
                    continue;
                }

                result.add(freightIndex);
            }
        } catch (Exception e) {
            log.error("FBX 获取数据失败: {}", e.getMessage(), e);
        }
        return result;
    }

    private String getToken() {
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
