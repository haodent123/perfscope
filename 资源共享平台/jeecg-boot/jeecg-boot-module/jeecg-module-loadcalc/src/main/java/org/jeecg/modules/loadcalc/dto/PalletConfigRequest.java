package org.jeecg.modules.loadcalc.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PalletConfigRequest {
    @NotBlank
    private String palletType;

    @NotNull
    @Min(1)
    private Double length;

    @NotNull
    @Min(1)
    private Double width;

    @NotNull
    @Min(1)
    private Double height;

    @NotNull
    @Min(1)
    private Double maxLoadingHeight;

    @NotNull
    @Min(0)
    private Double payload;

    @NotNull
    @Min(0)
    private Double palletWeight;
}
