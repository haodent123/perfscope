package org.jeecg.modules.loadcalc.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PlacedCargoResponse {
    private String id;
    private String cargoId;
    private String cargoName;
    private Integer pieceNo;
    private Double posX;
    private Double posY;
    private Double posZ;
    private Double length;
    private Double width;
    private Double height;
    private Double rotationX;
    private Double rotationY;
    private Double rotationZ;
    private String color;
    private Double weight;
}
