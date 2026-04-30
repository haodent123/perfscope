package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.LengthUnit;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UnitConvertRequest {
    @NotNull
    private LengthUnit targetUnit;
}
