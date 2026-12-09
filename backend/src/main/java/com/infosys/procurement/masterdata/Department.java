package com.infosys.procurement.masterdata;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "departments")
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Column(name = "cost_center", nullable = false, length = 40)
    private String costCenter;

    @Column(name = "manager_name", nullable = false, length = 150)
    private String managerName;

    @Column(name = "manager_email", length = 150)
    private String managerEmail;

    @Column(name = "annual_budget", nullable = false, precision = 14, scale = 2)
    private BigDecimal annualBudget = BigDecimal.ZERO;

    @Column(name = "approval_levels", nullable = false)
    private Integer approvalLevels = 1;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Department() {}

    public Department(String code, String name, String costCenter, String managerName,
                      String managerEmail, BigDecimal annualBudget, Integer approvalLevels, boolean active) {
        this.code = code;
        this.name = name;
        this.costCenter = costCenter;
        this.managerName = managerName;
        this.managerEmail = managerEmail;
        this.annualBudget = annualBudget == null ? BigDecimal.ZERO : annualBudget;
        this.approvalLevels = approvalLevels == null ? 1 : approvalLevels;
        this.active = active;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getCostCenter() { return costCenter; }
    public String getManagerName() { return managerName; }
    public String getManagerEmail() { return managerEmail; }
    public BigDecimal getAnnualBudget() { return annualBudget; }
    public Integer getApprovalLevels() { return approvalLevels; }
    public boolean isActive() { return active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setCode(String code) { this.code = code; }
    public void setName(String name) { this.name = name; }
    public void setCostCenter(String costCenter) { this.costCenter = costCenter; }
    public void setManagerName(String managerName) { this.managerName = managerName; }
    public void setManagerEmail(String managerEmail) { this.managerEmail = managerEmail; }
    public void setAnnualBudget(BigDecimal annualBudget) { this.annualBudget = annualBudget; }
    public void setApprovalLevels(Integer approvalLevels) { this.approvalLevels = approvalLevels; }
    public void setActive(boolean active) { this.active = active; }
}
