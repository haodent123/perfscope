package org.jeecg.modules.loadcalc.repository;

import org.jeecg.modules.loadcalc.entity.PriceCalculation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PriceCalculationRepository extends JpaRepository<PriceCalculation, String> {
    Optional<PriceCalculation> findByCalculationId(String calculationId);
}
