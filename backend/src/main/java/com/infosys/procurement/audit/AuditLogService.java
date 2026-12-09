package com.infosys.procurement.audit;

import com.infosys.procurement.auth.SecurityUtils;
import com.infosys.procurement.auth.User;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuditLogService {

    private final AuditLogRepository repository;

    public AuditLogService(AuditLogRepository repository) {
        this.repository = repository;
    }

    public AuditLog record(String module, String action, String entityType, String entityId, String details) {
        Optional<User> currentUser = SecurityUtils.getAuthenticatedUser();
        String actorEmail = currentUser.map(User::getEmail).orElse("system@procura.com");
        String actorName = currentUser.map(User::getName).orElse("System");
        String actorRole = currentUser.map(u -> u.getRole().name()).orElse("SYSTEM");

        AuditLog entry = new AuditLog(
            module,
            action,
            entityType,
            entityId,
            actorEmail,
            actorName,
            actorRole,
            details
        );
        return repository.save(entry);
    }

    public AuditLog recordForActor(String module, String action, String entityType, String entityId,
                                   String actorEmail, String actorName, String actorRole, String details) {
        AuditLog entry = new AuditLog(
            module,
            action,
            entityType,
            entityId,
            actorEmail,
            actorName,
            actorRole,
            details
        );
        return repository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> list(String module, String search) {
        String mod = (module == null || module.isBlank() || "ALL".equalsIgnoreCase(module)) ? null : module.trim();
        String q = (search == null || search.isBlank()) ? null : search.trim();
        List<AuditLog> results = repository.findFiltered(mod, q);
        return results.size() > 200 ? results.subList(0, 200) : results;
    }

    @Transactional(readOnly = true)
    public List<AuditLog> recent() {
        return repository.findTop20ByOrderByCreatedAtDesc();
    }
}
