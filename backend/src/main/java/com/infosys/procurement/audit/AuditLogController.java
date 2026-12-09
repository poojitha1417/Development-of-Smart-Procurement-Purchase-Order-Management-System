package com.infosys.procurement.audit;

import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public List<AuditLog> list(
        @RequestParam(required = false) String module,
        @RequestParam(required = false) String search
    ) {
        return auditLogService.list(module, search);
    }

    @GetMapping("/recent")
    public List<AuditLog> recent() {
        return auditLogService.recent();
    }
}
