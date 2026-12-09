package com.infosys.procurement.requisition;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record RequisitionItemRequest(
    Long id,
    @NotBlank(message = "Item name is required") @Size(max = 200, message = "Item name cannot exceed 200 characters") String itemName,
    @Size(max = 500, message = "Description cannot exceed 500 characters") String description,
    @NotNull(message = "Quantity is required") @Min(value = 1, message = "Quantity must be at least 1") Integer quantity,
    @NotBlank(message = "Unit of measurement is required") @Size(max = 50, message = "Unit of measure cannot exceed 50 characters") String unitOfMeasure,
    @NotNull(message = "Estimated unit price is required") @DecimalMin(value = "0.00", message = "Price cannot be negative") BigDecimal estimatedUnitPrice
) {}
