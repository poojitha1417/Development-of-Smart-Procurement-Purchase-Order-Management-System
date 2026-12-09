package com.infosys.procurement.requisition;

import java.math.BigDecimal;

public record RequisitionMetricsResponse(
    long totalRequisitions,
    long draftCount,
    long pendingCount,
    long approvedCount,
    long rejectedCount,
    BigDecimal totalEstimatedSpend,
    BigDecimal approvedSpend
) {}
