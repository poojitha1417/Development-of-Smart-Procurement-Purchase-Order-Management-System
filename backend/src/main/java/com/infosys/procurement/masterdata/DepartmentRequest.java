package com.infosys.procurement.masterdata;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record DepartmentRequest(
    @NotBlank @Size(max = 20) String code,
    @NotBlank @Size(max = 120) String name,
    @NotBlank @Size(max = 40) String costCenter,
    @NotBlank @Size(max = 150) String managerName,
    @Email @Size(max = 150) String managerEmail,
    @NotNull @DecimalMin("0.00") BigDecimal annualBudget,
    @NotNull @Min(1) @Max(3) Integer approvalLevels,
    Boolean active
) {}
