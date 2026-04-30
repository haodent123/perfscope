package org.jeecg.modules.loadcalc.repository;

import org.jeecg.modules.loadcalc.entity.Equipment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EquipmentRepository extends JpaRepository<Equipment, String> {
    List<Equipment> findByCalculationIdOrderBySortOrderAsc(String calculationId);
}
