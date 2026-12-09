package com.infosys.procurement.report.dto;

import java.util.List;

public record ReportPageResponse<T>(
    List<T> content,
    int page,
    int size,
    long totalElements,
    int totalPages
) {}
