package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.DoorPlacement;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EquipmentResponse {
    private String id;
    private String name;
    private Boolean isStandard;
    private String standardCode;
    private DoorPlacement doorPlacement;
    private Double length;
    private Double width;
    private Double height;
    private Double doorWidth;
    private Double doorHeight;
    private Double maxPayload;
    private Double taraWeight;
    private Double lengthScalePct;
    private Double widthScalePct;
    private Double heightScalePct;
    private Double effectiveLength;
    private Double effectiveWidth;
    private Double effectiveHeight;
    private Double effectiveDoorWidth;
    private Double effectiveDoorHeight;
    private Double volumeCbm;
    private Integer sortOrder;
}
