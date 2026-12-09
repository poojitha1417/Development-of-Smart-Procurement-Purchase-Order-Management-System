package com.infosys.procurement.audit;

import com.infosys.procurement.auth.SecurityUtils;
import com.infosys.procurement.auth.User;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class WorkflowNotificationService {

    private final WorkflowNotificationRepository repository;

    public WorkflowNotificationService(WorkflowNotificationRepository repository) {
        this.repository = repository;
    }

    public WorkflowNotification notify(String title, String message, String category, String targetRole, String relatedId) {
        return repository.save(new WorkflowNotification(title, message, category, targetRole, relatedId));
    }

    @Transactional(readOnly = true)
    public List<WorkflowNotification> listForCurrentUser() {
        String userRole = SecurityUtils.getAuthenticatedUser()
            .map(u -> u.getRole().name())
            .orElse("ALL");

        return repository.findTop30ByOrderByCreatedAtDesc().stream()
            .filter(n -> "ALL".equalsIgnoreCase(n.getTargetRole())
                || "ROLE_ADMIN".equalsIgnoreCase(userRole)
                || userRole.equalsIgnoreCase(n.getTargetRole()))
            .collect(Collectors.toList());
    }

    public WorkflowNotification markRead(Long id) {
        WorkflowNotification notification = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        notification.setRead(true);
        return repository.save(notification);
    }

    public void markAllRead() {
        List<WorkflowNotification> unread = repository.findByReadFalse();
        for (WorkflowNotification n : unread) {
            n.setRead(true);
        }
        repository.saveAll(unread);
    }
}
