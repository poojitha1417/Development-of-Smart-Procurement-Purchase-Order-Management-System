package com.infosys.procurement.masterdata;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcurementCategoryRepository extends JpaRepository<ProcurementCategory, Long> {
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
    List<ProcurementCategory> findAllByOrderByNameAsc();
}
