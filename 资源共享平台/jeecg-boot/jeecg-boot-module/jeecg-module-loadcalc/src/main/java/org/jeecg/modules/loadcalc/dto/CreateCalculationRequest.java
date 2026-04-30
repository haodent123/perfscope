package org.jeecg.modules.loadcalc.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateCalculationRequest {
    private String referenceNo;
}
