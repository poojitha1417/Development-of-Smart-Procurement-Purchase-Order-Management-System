package com.infosys.procurement.supplier;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record SupplierRequest(
    @NotBlank @Size(max = 30) String supplierCode,
    @NotBlank @Size(max = 150) String name,
    @NotBlank @Email @Size(max = 150) String email,
    @Size(max = 30) String phone,
    @NotBlank @Size(max = 100) String category,
    @Size(max = 500) String address,
    SupplierStatus status,
    ComplianceStatus complianceStatus,
    @DecimalMin("1.00") @DecimalMax("5.00") BigDecimal performanceRating,
    @Size(max = 60) String taxId,
    @Size(max = 500) String complianceNotes
) {}
