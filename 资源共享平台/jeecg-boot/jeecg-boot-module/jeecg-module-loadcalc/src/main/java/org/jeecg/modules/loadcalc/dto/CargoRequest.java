package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.CargoType;
import org.jeecg.modules.loadcalc.enums.LengthUnit;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CargoRequest {
    private String id;

    @NotBlank
    private String name;

    @NotNull
    private CargoType cargoType;

    private Double length;
    private Double width;
    private Double height;
    private Double diameter;

    @NotNull
    @Min(1)
    private Integer quantity;

    @NotNull
    @Min(0)
    private Double weightPerPiece;

    private String color;
    private Boolean rotationAllowed;
    private Boolean stackingAllowed;
    private Boolean stackOnTop;
    private Boolean stackUnder;
    private Boolean includeInLoading;
    private LengthUnit lengthUnit;
    private Integer sortOrder;
}
