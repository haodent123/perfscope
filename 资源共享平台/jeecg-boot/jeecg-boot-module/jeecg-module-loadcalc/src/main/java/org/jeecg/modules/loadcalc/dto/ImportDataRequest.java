package org.jeecg.modules.loadcalc.dto;

import org.jeecg.modules.loadcalc.enums.CargoType;
import lombok.Data;

import java.util.List;

@Data
public class ImportDataRequest {
    private List<ImportCargoItem> items;

    @Data
    public static class ImportCargoItem {
        private String name;
        private CargoType cargoType;
        private Double length;
        private Double width;
        private Double height;
        private Double diameter;
        private Integer quantity;
        private Double weightPerPiece;
        private String color;
    }
}
