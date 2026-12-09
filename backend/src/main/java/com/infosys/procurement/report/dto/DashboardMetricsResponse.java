package com.infosys.procurement.report.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardMetricsResponse(
    // Supplier KPIs
    long totalSuppliers,
    long activeSuppliers,
    long inactiveSuppliers,

    // Requisition KPIs
    long totalRequisitions,
    long pendingRequisitions,
    long approvedRequisitions,
    long rejectedRequisitions,
    long draftRequisitions,

    // Purchase Order KPIs
    long totalOrders,
    long draftOrders,
    long issuedOrders,
    long acknowledgedOrders,
    long receivedOrders,
    long cancelledOrders,

    // Financial Totals
    BigDecimal totalCommittedSpend,
    BigDecimal totalReceivedSpend,
    BigDecimal totalRequisitionValue,

    // Visual Trends and Distribution Data
    List<MonthlySpendItem> monthlySpendingTrends,
    List<StatusDistributionItem> orderStatusDistribution,
    List<DepartmentSpendItem> departmentSpending,
    List<TopSupplierItem> topSuppliers
) {}
