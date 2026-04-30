package org.jeecg.modules.loadcalc.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class LoadingResultResponse {
    private String id;
    private String calculationId;
    private String referenceNo;
    private Integer totalPieces;
    private Double totalWeightKg;
    private Double totalVolumeCbm;
    private Double spaceUtilizationPct;
    private Double weightUtilizationPct;
    private Double equipmentVolumeCbm;
    private Double equipmentMaxPayloadKg;
    private Boolean isSuccess;
    private String message;
    private String shareToken;
    private String shareUrl;
    private List<PlacedCargoResponse> placedCargos;
    private String equipmentId;
    private String equipmentName;
    private Double equipmentLength;
    private Double equipmentWidth;
    private Double equipmentHeight;
    private Integer containerIndex;
    private LocalDateTime createdAt;
}
