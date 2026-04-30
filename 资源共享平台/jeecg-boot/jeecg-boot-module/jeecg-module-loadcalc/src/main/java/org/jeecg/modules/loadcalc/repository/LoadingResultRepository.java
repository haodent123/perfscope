package org.jeecg.modules.loadcalc.repository;

import org.jeecg.modules.loadcalc.entity.LoadingResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LoadingResultRepository extends JpaRepository<LoadingResult, String> {
    Optional<LoadingResult> findByCalculationId(String calculationId);
    Optional<LoadingResult> findByShareToken(String shareToken);
}
