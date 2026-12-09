package com.infosys.procurement.supplier;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    List<Supplier> findByNameContainingIgnoreCaseOrSupplierCodeContainingIgnoreCaseOrEmailContainingIgnoreCase(
        String name, String supplierCode, String email);
    boolean existsBySupplierCodeIgnoreCase(String supplierCode);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsBySupplierCodeIgnoreCaseAndIdNot(String supplierCode, Long id);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    long countByStatus(SupplierStatus status);
}
