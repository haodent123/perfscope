package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.CalculationType;
import org.jeecg.modules.loadcalc.enums.PriceGroup;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PriceRowResponse {
    private String id;
    private PriceGroup priceGroup;
    private String description;
    private CalculationType calculationType;
    private Double units;
    private Double pricePerUnit;
    private String currency;
    private Double roe;
    private Double totalLocalCurrency;
    private Double totalPriceInEur;
    private Integer sortOrder;
}
