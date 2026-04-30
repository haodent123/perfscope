package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.CalculationType;
import org.jeecg.modules.loadcalc.enums.PriceGroup;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PriceRowRequest {
    private String id;

    @NotNull
    private PriceGroup priceGroup;

    @NotBlank
    private String description;

    @NotNull
    private CalculationType calculationType;

    @NotNull
    private Double units;

    @NotNull
    private Double pricePerUnit;

    @NotBlank
    private String currency;

    @NotNull
    private Double roe;

    private Integer sortOrder;
}
