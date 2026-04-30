package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.CalculationStatus;
import org.jeecg.modules.loadcalc.enums.LoadingMode;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class CalculationResponse {
    private String id;
    private String referenceNo;
    private CalculationStatus status;
    private LoadingMode loadingMode;
    private Integer cargoCount;
    private Integer equipmentCount;
    private Boolean hasResult;
    private Boolean hasPrice;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
