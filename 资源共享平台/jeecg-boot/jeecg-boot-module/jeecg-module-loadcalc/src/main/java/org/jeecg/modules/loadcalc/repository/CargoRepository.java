package org.jeecg.modules.loadcalc.repository;

import org.jeecg.modules.loadcalc.entity.Cargo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CargoRepository extends JpaRepository<Cargo, String> {
    List<Cargo> findByCalculationIdOrderBySortOrderAsc(String calculationId);
    List<Cargo> findByCalculationIdAndIncludeInLoadingTrue(String calculationId);
}
