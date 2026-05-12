package org.jeecg.modules.freight.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@Data
public class FreightTrend4VO {
    // 市场趋势线
    private List<MarketPoint> marketLine;
    // 成本价打点
    private List<QuotePoint> costPoints;
    // 中标价打点
    private List<QuotePoint> winPoints;
    // 未中标打点
    private List<QuotePoint> losePoints;

    @Data
    public static class MarketPoint {
        private Date date;
        private BigDecimal value;
        private String indexName;
    }

    @Data
    public static class QuotePoint {
        private Date date;
        private BigDecimal value;
        private String customerName;
    }
}
