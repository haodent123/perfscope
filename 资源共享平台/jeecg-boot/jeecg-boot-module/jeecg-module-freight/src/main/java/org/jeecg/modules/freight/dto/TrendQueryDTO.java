package org.jeecg.modules.freight.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

@Data
public class TrendQueryDTO {
    private String transportType;   // CONTAINER / BULK
    private String routeCode;       // 航线代码
    private String portFrom;        // 启运港
    private String portTo;          // 目的港

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date periodStart;       // 周期起

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date periodEnd;         // 周期止
}
