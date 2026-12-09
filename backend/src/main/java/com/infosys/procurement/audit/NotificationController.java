package com.infosys.procurement.audit;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final WorkflowNotificationService notificationService;

    public NotificationController(WorkflowNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<WorkflowNotification> list() {
        return notificationService.listForCurrentUser();
    }

    @PatchMapping("/{id}/read")
    public WorkflowNotification markRead(@PathVariable Long id) {
        return notificationService.markRead(id);
    }

    @PostMapping("/read-all")
    public Map<String, String> markAllRead() {
        notificationService.markAllRead();
        return Map.of("status", "ok");
    }
}
