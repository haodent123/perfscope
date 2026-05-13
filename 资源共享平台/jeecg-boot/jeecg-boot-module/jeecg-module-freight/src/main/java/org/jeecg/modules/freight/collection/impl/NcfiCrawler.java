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
            List<String> routeNames = fetchRouteNames();
            if (routeNames.isEmpty()) {
                log.warn("NCFI 航线列表为空");
                return result;
            }

            List<FreightIndex> allData = fetchData(routeNames, null, null);
            if (allData.isEmpty()) {
                return result;
            }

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
            // NCFI names 接口返回: {"errCode":0,"errMsg":"...","result":["综合指数",...]}
            if (json.getIntValue("errCode") != 0) {
                log.warn("NCFI 航线列表响应异常: {}", json.getString("errMsg"));
                return names;
            }

            JSONArray resultArr = json.getJSONArray("result");
            if (resultArr != null) {
                for (int i = 0; i < resultArr.size(); i++) {
                    names.add(resultArr.getString(i));
                }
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

            HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<>(params, headers);
            ResponseEntity<String> response = restTemplate.exchange(
                DATA_URL, HttpMethod.POST, requestEntity, String.class);

            if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
                log.warn("NCFI 数据请求失败: {}", response.getStatusCode());
                return result;
            }

            JSONObject json = JSON.parseObject(response.getBody());
            // NCFI line 接口返回: {"errCode":0,"errMsg":"...","result":[...]}
            if (json.getIntValue("errCode") != 0) {
                log.warn("NCFI 数据响应异常: {}", json.getString("errMsg"));
                return result;
            }

            JSONArray data = json.getJSONArray("result");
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
