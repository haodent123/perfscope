package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.Incoterm;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class PriceCalculationRequest {
    @NotBlank
    private String quotedCurrency;

    private String freeTextNotes;
    private Incoterm incoterm;
    private String incotermLocation;

    private List<PriceRowRequest> priceRows;
}
