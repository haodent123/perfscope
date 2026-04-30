package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.DoorPlacement;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EquipmentRequest {
    private String id;

    @NotBlank
    private String name;

    private Boolean isStandard;
    private String standardCode;

    @NotNull
    private DoorPlacement doorPlacement;

    @NotNull
    @Min(1)
    private Double length;

    @NotNull
    @Min(1)
    private Double width;

    @NotNull
    @Min(1)
    private Double height;

    private Double doorWidth;
    private Double doorHeight;

    @NotNull
    @Min(0)
    private Double maxPayload;

    private Double taraWeight;
    private Double lengthScalePct;
    private Double widthScalePct;
    private Double heightScalePct;
    private Integer sortOrder;
}
