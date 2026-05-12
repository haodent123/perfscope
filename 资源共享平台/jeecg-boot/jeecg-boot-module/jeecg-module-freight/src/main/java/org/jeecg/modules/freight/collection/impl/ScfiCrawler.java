package org.jeecg.modules.freight.collection.impl;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.collection.IndexCrawler;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.jeecg.modules.freight.service.IFreightIndexRouteMappingService;
import org.jeecg.modules.freight.service.IFreightIndexService;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Component
public class ScfiCrawler implements IndexCrawler {

    private static final String SINGLE_URL = "https://www.sse.net.cn/index/singleIndex?indexType=scfi";

    @Autowired
    private IFreightIndexService freightIndexService;

    @Autowired
    private IFreightIndexRouteMappingService routeMappingService;

    @Override
    public String getIndexName() {
        return "SCFI";
    }

    @Override
    public List<FreightIndex> fetchLatest() {
        List<FreightIndex> result = new ArrayList<>();
        try {
            Document doc = Jsoup.connect(SINGLE_URL)
                .timeout(30000)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                .get();

            Date indexDate = parseDate(doc);
            Elements rows = doc.select("table tr");

            for (Element row : rows) {
                Elements tds = row.select("td");
                if (tds.size() < 6) continue;

                String routeName = tds.get(0).text().trim();
                String unit = tds.get(1).text().trim();
                String weight = tds.get(2).text().trim();
                String prevValue = tds.get(3).text().trim();
                String currValue = tds.get(4).text().trim();
                String change = tds.get(5).text().trim();

                if (currValue.isEmpty() || "-".equals(currValue)) continue;

                String indexRouteCode = mapRouteName(routeName);
                FreightIndexRouteMapping mapping = routeMappingService.getByIndexAndCode("SCFI", indexRouteCode);
                if (mapping == null) {
                    log.warn("SCFI 映射未找到: {} -> {}", routeName, indexRouteCode);
                    continue;
                }

                FreightIndex entity = new FreightIndex();
                entity.setIndexName("SCFI");
                entity.setIndexCode(indexRouteCode);
                entity.setRouteCode(mapping.getSystemRouteCode());
                entity.setPortFrom(mapping.getPortFrom());
                entity.setPortTo(mapping.getPortTo());
                entity.setAreaFrom(mapping.getAreaFrom());
                entity.setAreaTo(mapping.getAreaTo());
                entity.setIndexDate(indexDate);
                entity.setIndexValue(new BigDecimal(currValue));
                entity.setUnit(unit);
                entity.setDataSource("上海航运交易所");
                entity.setRemark(String.format("权重:%s, 涨跌:%s", weight, change));
                result.add(entity);
            }
            log.info("SCFI 采集完成: {} 条", result.size());
        } catch (Exception e) {
            log.error("SCFI 采集失败: {}", e.getMessage(), e);
        }
        return result;
    }

    @Override
    public List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate) {
        log.warn("SCFI fetchHistory 暂未实现");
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

    private String mapRouteName(String routeName) {
        Map<String, String> routeMap = new LinkedHashMap<>();
        routeMap.put("综合指数", "SCFI-T");
        routeMap.put("欧洲（基本港）", "SCFI-EU");
        routeMap.put("地中海（基本港）", "SCFI-MED");
        routeMap.put("美西（基本港）", "SCFI-USWC");
        routeMap.put("美东（基本港）", "SCFI-USEC");
        routeMap.put("波斯湾（迪拜）", "SCFI-PG");
        routeMap.put("澳新（墨尔本）", "SCFI-ANZ");
        routeMap.put("西非（拉各斯）", "SCFI-WAF");
        routeMap.put("南非（德班）", "SCFI-SAF");
        routeMap.put("南美（桑托斯）", "SCFI-SAM");
        routeMap.put("日本关西（基本港）", "SCFI-JPW");
        routeMap.put("日本关东（基本港）", "SCFI-JPE");
        routeMap.put("东南亚（新加坡）", "SCFI-SEA");
        routeMap.put("韩国（釜山）", "SCFI-KOR");
        return routeMap.getOrDefault(routeName, routeName);
    }

    private Date parseDate(Document doc) {
        String dateStr = doc.select("input[name='indexDate']").attr("value");
        if (dateStr.isEmpty()) return new Date();
        try {
            LocalDate ld = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            return Date.from(ld.atStartOfDay(ZoneId.systemDefault()).toInstant());
        } catch (Exception e) {
            log.warn("SCFI 日期解析失败: {}", dateStr);
            return new Date();
        }
    }
}
