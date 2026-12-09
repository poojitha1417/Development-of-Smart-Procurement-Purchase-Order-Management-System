package com.infosys.procurement.report.dto;

import java.math.BigDecimal;

public record TopSupplierItem(
    Long supplierId,
    String supplierCode,
    String supplierName,
    long orderCount,
    BigDecimal totalSpend,
    boolean active
) {}
