package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.LoadingOrder;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PackingRuleResponse {
    private String id;
    private String cargoId;
    private String cargoName;
    private Boolean standard0Allowed;
    private Boolean standard90Allowed;
    private Boolean turnUp0Allowed;
    private Boolean turnUp90Allowed;
    private Boolean turnSide0Allowed;
    private Boolean turnSide90Allowed;
    private Boolean noOverstack;
    private Boolean noUnderstack;
    private LoadingOrder loadingOrder;
    private Boolean includeInLoading;
}
