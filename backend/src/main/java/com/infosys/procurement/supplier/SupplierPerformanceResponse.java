package com.infosys.procurement.supplier;

import java.math.BigDecimal;

public record SupplierPerformanceResponse(
    Long supplierId,
    String supplierCode,
    String name,
    String category,
    SupplierStatus status,
    ComplianceStatus complianceStatus,
    BigDecimal performanceRating,
    long totalOrders,
    long fulfilledOrders,
    long activeOrders,
    long cancelledOrders,
    double fulfillmentRate,
    BigDecimal totalCommittedSpend
) {}
