package com.infosys.procurement.report.dto;

import java.math.BigDecimal;

public record StatusDistributionItem(
    String status,
    long count,
    BigDecimal totalAmount,
    double percentage
) {}
