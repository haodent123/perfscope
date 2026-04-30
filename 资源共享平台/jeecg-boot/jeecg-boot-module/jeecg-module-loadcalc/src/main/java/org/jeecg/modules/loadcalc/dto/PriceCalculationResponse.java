package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.Incoterm;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class PriceCalculationResponse {
    private String id;
    private String calculationId;
    private String quotedCurrency;
    private Double totalInQuotedCurrency;
    private Double totalInEur;
    private String freeTextNotes;
    private Incoterm incoterm;
    private String incotermLocation;
    private Double teuCount;
    private Integer equipmentCount;
    private Double totalWeightKg;
    private Double totalVolumeCbm;
    private List<PriceRowResponse> priceRows;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
