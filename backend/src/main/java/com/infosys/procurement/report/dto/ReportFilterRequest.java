package com.infosys.procurement.report.dto;

import com.infosys.procurement.order.OrderStatus;
import com.infosys.procurement.requisition.RequisitionPriority;
import com.infosys.procurement.requisition.RequisitionStatus;

import java.time.LocalDate;

public record ReportFilterRequest(
    LocalDate startDate,
    LocalDate endDate,
    Long supplierId,
    String department,
    RequisitionStatus requisitionStatus,
    RequisitionPriority requisitionPriority,
    OrderStatus orderStatus
) {}
