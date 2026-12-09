package com.infosys.procurement.report.dto;

import java.math.BigDecimal;

public record DepartmentSpendItem(
    String department,
    long count,
    BigDecimal totalAmount,
    double percentage
) {}
