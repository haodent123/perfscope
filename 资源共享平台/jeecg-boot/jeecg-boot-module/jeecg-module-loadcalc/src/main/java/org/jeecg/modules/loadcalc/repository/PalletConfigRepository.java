package org.jeecg.modules.loadcalc.repository;

import org.jeecg.modules.loadcalc.entity.PalletConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PalletConfigRepository extends JpaRepository<PalletConfig, String> {
    Optional<PalletConfig> findByCalculationId(String calculationId);
}
