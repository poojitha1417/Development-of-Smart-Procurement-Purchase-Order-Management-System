package com.infosys.procurement.requisition;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record RequisitionRequest(
    @NotBlank(message = "Requester name is required") @Size(max = 150, message = "Requester name cannot exceed 150 characters") String requesterName,
    @NotBlank(message = "Department is required") @Size(max = 100, message = "Department cannot exceed 100 characters") String department,
    LocalDate requisitionDate,
    @NotNull(message = "Required delivery date is required") LocalDate requiredDeliveryDate,
    RequisitionPriority priority,
    RequisitionStatus status,
    @NotBlank(message = "Business justification is required") @Size(max = 1000, message = "Business justification cannot exceed 1000 characters") String businessJustification,
    Long supplierId,
    String supplierName,
    @NotEmpty(message = "At least one item is required in the requisition")
    List<@Valid RequisitionItemRequest> items
) {}
