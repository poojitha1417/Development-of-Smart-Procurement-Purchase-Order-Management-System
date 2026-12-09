package com.infosys.procurement.masterdata;

import jakarta.validation.constraints.*;

public record ProcurementCategoryRequest(
    @NotBlank @Size(max = 30) String code,
    @NotBlank @Size(max = 100) String name,
    @Size(max = 400) String description,
    @NotNull @Min(1) @Max(3) Integer defaultApprovalLevel,
    Boolean active
) {}
