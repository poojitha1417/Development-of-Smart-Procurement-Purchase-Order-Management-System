package com.infosys.procurement.masterdata;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProcurementSettingRequest(
    @NotBlank @Size(max = 150) String organizationName,
    @NotBlank @Size(max = 10) String currencyCode,
    @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal defaultTaxRate,
    @NotNull @DecimalMin("0.00") BigDecimal defaultShippingAmount,
    @NotNull @DecimalMin("0.00") BigDecimal level2ApprovalThreshold,
    @NotNull @DecimalMin("0.00") BigDecimal level3ApprovalThreshold,
    @NotNull @Min(1) @Max(90) Integer escalationSlaDays,
    boolean autoRouteByThreshold,
    boolean emailAlertsEnabled
) {}
