package org.jeecg.modules.loadcalc.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PalletConfigResponse {
    private String id;
    private String palletType;
    private Double length;
    private Double width;
    private Double height;
    private Double maxLoadingHeight;
    private Double payload;
    private Double palletWeight;
}
