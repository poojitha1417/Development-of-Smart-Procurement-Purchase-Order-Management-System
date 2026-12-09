package com.infosys.procurement.report.dto;

import java.math.BigDecimal;

public record MonthlySpendItem(
    String month,
    BigDecimal totalSpend,
    long orderCount
) {}
