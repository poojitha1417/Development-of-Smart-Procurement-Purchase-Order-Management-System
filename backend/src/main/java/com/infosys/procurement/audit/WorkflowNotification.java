package com.infosys.procurement.audit;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "workflow_notifications")
public class WorkflowNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(name = "target_role", length = 40)
    private String targetRole = "ALL";

    @Column(name = "related_id", length = 60)
    private String relatedId;

    @Column(name = "is_read", nullable = false)
    private boolean read = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected WorkflowNotification() {}

    public WorkflowNotification(String title, String message, String category, String targetRole, String relatedId) {
        this.title = title;
        this.message = message;
        this.category = category;
        this.targetRole = (targetRole == null || targetRole.isBlank()) ? "ALL" : targetRole;
        this.relatedId = relatedId;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getCategory() { return category; }
    public String getTargetRole() { return targetRole; }
    public String getRelatedId() { return relatedId; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
