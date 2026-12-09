package com.infosys.procurement.order;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateOrderFromRequisitionRequest(
    Long supplierId,
    LocalDate orderDate,
    @NotNull(message = "Expected delivery date is required") LocalDate expectedDeliveryDate,
    @NotBlank(message = "Payment terms are required") String paymentTerms,
    @NotBlank(message = "Delivery address is required") String deliveryAddress,
    @DecimalMin(value = "0.00", message = "Tax amount cannot be negative") BigDecimal taxAmount,
    @DecimalMin(value = "0.00", message = "Shipping amount cannot be negative") BigDecimal shippingAmount,
    String notes,
    OrderStatus status,
    String actor
) {}
