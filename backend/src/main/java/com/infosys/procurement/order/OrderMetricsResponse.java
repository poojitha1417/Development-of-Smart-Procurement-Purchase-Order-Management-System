package com.infosys.procurement.order;

import java.math.BigDecimal;

public record OrderMetricsResponse(
    long totalOrders,
    long draftCount,
    long issuedCount,
    long acknowledgedCount,
    long partiallyReceivedCount,
    long receivedCount,
    long cancelledCount,
    BigDecimal totalCommittedSpend,
    BigDecimal receivedSpend
) {}
