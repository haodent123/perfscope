package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.CargoType;
import org.jeecg.modules.loadcalc.enums.LengthUnit;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CargoResponse {
    private String id;
    private String name;
    private CargoType cargoType;
    private Double length;
    private Double width;
    private Double height;
    private Double diameter;
    private Integer quantity;
    private Double weightPerPiece;
    private Double weightTotal;
    private Double volume;
    private String color;
    private Boolean rotationAllowed;
    private Boolean stackingAllowed;
    private Boolean stackOnTop;
    private Boolean stackUnder;
    private Boolean includeInLoading;
    private LengthUnit lengthUnit;
    private Integer sortOrder;
}
