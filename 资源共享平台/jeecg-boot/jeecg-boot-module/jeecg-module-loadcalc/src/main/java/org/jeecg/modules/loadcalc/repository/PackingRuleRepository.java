package org.jeecg.modules.loadcalc.repository;

import org.jeecg.modules.loadcalc.entity.PackingRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PackingRuleRepository extends JpaRepository<PackingRule, String> {
    List<PackingRule> findByCalculationId(String calculationId);
    Optional<PackingRule> findByCalculationIdAndCargoId(String calculationId, String cargoId);
}
