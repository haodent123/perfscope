package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.LoadingMode;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LoadingModeRequest {
    @NotNull
    private LoadingMode loadingMode;
}
