package org.jeecg.modules.loadcalc.algorithm;

import org.jeecg.modules.loadcalc.entity.PlacedCargo;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a loaded pallet unit.
 * Contains the pallet dimensions, total weight, and the cargo placed on it.
 */
@Data
public class PalletUnit {
    private String id;
    private double length;
    private double width;
    private double height;      // actual stack height (may include pallet height)
    private double weight;      // total weight (cargo + pallet)
    private double palletHeight;
    private List<PlacedCargo> innerCargos = new ArrayList<>();
}
