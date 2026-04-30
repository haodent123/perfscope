package org.jeecg.modules.loadcalc.algorithm;

import org.jeecg.modules.loadcalc.entity.Cargo;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Result of pallet building: successfully loaded pallets and oversized cargos
 * that could not fit on any pallet.
 */
@Data
public class PalletBuildResult {
    private List<PalletUnit> pallets = new ArrayList<>();
    private List<Cargo> oversizedCargos = new ArrayList<>();
}
