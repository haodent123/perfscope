package org.jeecg.modules.loadcalc.repository;

import org.jeecg.modules.loadcalc.entity.PlacedCargo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PlacedCargoRepository extends JpaRepository<PlacedCargo, String> {
    List<PlacedCargo> findByLoadingResultIdOrderByPieceNoAsc(String loadingResultId);
}
