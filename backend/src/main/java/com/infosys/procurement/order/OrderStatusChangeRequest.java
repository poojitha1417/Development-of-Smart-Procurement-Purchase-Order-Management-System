package com.infosys.procurement.order;

import jakarta.validation.constraints.NotNull;

public record OrderStatusChangeRequest(
    @NotNull(message = "Target status is required") OrderStatus status,
    String actor,
    String comments
) {}
