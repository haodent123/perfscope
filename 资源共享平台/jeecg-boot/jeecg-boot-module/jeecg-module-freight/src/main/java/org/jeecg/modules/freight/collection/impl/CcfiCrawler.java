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
public class CcfiCrawler implements IndexCrawler {

    private static final String SINGLE_URL = "https://www.sse.net.cn/index/singleIndex?indexType=ccfi";

    @Autowired
    private IFreightIndexService freightIndexService;

    @Autowired
    private IFreightIndexRouteMappingService routeMappingService;

    @Override
    public String getIndexName() {
        return "CCFI";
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
                if (tds.size() < 4) continue;

                String routeName = tds.get(0).text().trim();
                String currValue = tds.get(2).text().trim();
                String changePct = tds.get(3).text().trim();

                if (currValue.isEmpty() || "-".equals(currValue)) continue;

                String indexRouteCode = mapRouteName(routeName);
                FreightIndexRouteMapping mapping = routeMappingService.getByIndexAndCode("CCFI", indexRouteCode);
                if (mapping == null) {
                    log.warn("CCFI 映射未找到: {} -> {}", routeName, indexRouteCode);
                    continue;
                }

                FreightIndex entity = new FreightIndex();
                entity.setIndexName("CCFI");
                entity.setIndexCode(indexRouteCode);
                entity.setRouteCode(mapping.getSystemRouteCode());
                entity.setPortFrom(mapping.getPortFrom());
                entity.setPortTo(mapping.getPortTo());
                entity.setAreaFrom(mapping.getAreaFrom());
                entity.setAreaTo(mapping.getAreaTo());
                entity.setIndexDate(indexDate);
                entity.setIndexValue(new BigDecimal(currValue));
                entity.setUnit(mapping.getUnit());
                entity.setDataSource("上海航运交易所");
                entity.setRemark("环比涨跌: " + changePct + "%");
                result.add(entity);
            }
            log.info("CCFI 采集完成: {} 条", result.size());
        } catch (Exception e) {
            log.error("CCFI 采集失败: {}", e.getMessage(), e);
        }
        return result;
    }

    @Override
    public List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate) {
        log.warn("CCFI fetchHistory 暂未实现, from={}, to={}", fromDate, toDate);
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
        routeMap.put("综合指数", "CCFI-T");
        routeMap.put("日本航线", "CCFI-S01");
        routeMap.put("欧洲航线", "CCFI-S02");
        routeMap.put("美西航线", "CCFI-S03");
        routeMap.put("美东航线", "CCFI-S04");
        routeMap.put("韩国航线", "CCFI-S06");
        routeMap.put("东南亚航线", "CCFI-S07");
        routeMap.put("地中海航线", "CCFI-S08");
        routeMap.put("澳新航线", "CCFI-S09");
        routeMap.put("南非航线", "CCFI-S10");
        routeMap.put("南美航线", "CCFI-S13");
        routeMap.put("东西非航线", "CCFI-S14");
        routeMap.put("波红航线", "CCFI-S15");
        return routeMap.getOrDefault(routeName, routeName);
    }

    private Date parseDate(Document doc) {
        String dateStr = doc.select("input[name='indexDate']").attr("value");
        if (dateStr.isEmpty()) return new Date();
        try {
            LocalDate ld = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            return Date.from(ld.atStartOfDay(ZoneId.systemDefault()).toInstant());
        } catch (Exception e) {
            log.warn("CCFI 日期解析失败: {}", dateStr);
            return new Date();
        }
    }
}
