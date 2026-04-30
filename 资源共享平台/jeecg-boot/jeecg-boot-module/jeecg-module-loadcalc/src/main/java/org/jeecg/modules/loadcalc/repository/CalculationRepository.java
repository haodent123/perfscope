package org.jeecg.modules.loadcalc.repository;

import org.jeecg.modules.loadcalc.entity.Calculation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CalculationRepository extends JpaRepository<Calculation, String> {
    Optional<Calculation> findByReferenceNo(String referenceNo);
    boolean existsByReferenceNo(String referenceNo);
    List<Calculation> findAllByOrderByCreatedAtDesc();
}
