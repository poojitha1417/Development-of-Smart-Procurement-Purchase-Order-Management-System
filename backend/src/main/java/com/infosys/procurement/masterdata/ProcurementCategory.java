package com.infosys.procurement.masterdata;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "procurement_categories")
public class ProcurementCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 400)
    private String description;

    @Column(name = "default_approval_level", nullable = false)
    private Integer defaultApprovalLevel = 1;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected ProcurementCategory() {}

    public ProcurementCategory(String code, String name, String description, Integer defaultApprovalLevel, boolean active) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.defaultApprovalLevel = defaultApprovalLevel == null ? 1 : defaultApprovalLevel;
        this.active = active;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Integer getDefaultApprovalLevel() { return defaultApprovalLevel; }
    public boolean isActive() { return active; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCode(String code) { this.code = code; }
    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setDefaultApprovalLevel(Integer defaultApprovalLevel) { this.defaultApprovalLevel = defaultApprovalLevel; }
    public void setActive(boolean active) { this.active = active; }
}
