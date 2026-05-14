package org.jeecg.modules.freight.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

@Data
public class TrendQueryDTO {
    private String transportType;
    private String routeCode;
    private String areaTo;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date periodStart;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date periodEnd;
}
