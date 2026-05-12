package org.jeecg.modules.freight.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

@Data
public class FreightTrend3VO {
    private Date indexDate;         // 日期
    private String indexName;       // 指数名称（SCFI/CCFI/NCFI/BDI）
    private BigDecimal indexValue;  // 指数值
}
