package com.infosys.procurement.masterdata;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "procurement_settings")
public class ProcurementSetting {

    @Id
    private Long id = 1L;

    @Column(name = "organization_name", nullable = false, length = 150)
    private String organizationName = "Acme Corporation";

    @Column(name = "currency_code", nullable = false, length = 10)
    private String currencyCode = "USD";

    @Column(name = "default_tax_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal defaultTaxRate = new BigDecimal("8.00");

    @Column(name = "default_shipping_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal defaultShippingAmount = new BigDecimal("25.00");

    @Column(name = "level2_approval_threshold", nullable = false, precision = 12, scale = 2)
    private BigDecimal level2ApprovalThreshold = new BigDecimal("5000.00");

    @Column(name = "level3_approval_threshold", nullable = false, precision = 12, scale = 2)
    private BigDecimal level3ApprovalThreshold = new BigDecimal("25000.00");

    @Column(name = "escalation_sla_days", nullable = false)
    private Integer escalationSlaDays = 5;

    @Column(name = "auto_route_by_threshold", nullable = false)
    private boolean autoRouteByThreshold = true;

    @Column(name = "email_alerts_enabled", nullable = false)
    private boolean emailAlertsEnabled = true;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public ProcurementSetting() {}

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOrganizationName() { return organizationName; }
    public void setOrganizationName(String organizationName) { this.organizationName = organizationName; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public BigDecimal getDefaultTaxRate() { return defaultTaxRate; }
    public void setDefaultTaxRate(BigDecimal defaultTaxRate) { this.defaultTaxRate = defaultTaxRate; }
    public BigDecimal getDefaultShippingAmount() { return defaultShippingAmount; }
    public void setDefaultShippingAmount(BigDecimal defaultShippingAmount) { this.defaultShippingAmount = defaultShippingAmount; }
    public BigDecimal getLevel2ApprovalThreshold() { return level2ApprovalThreshold; }
    public void setLevel2ApprovalThreshold(BigDecimal level2ApprovalThreshold) { this.level2ApprovalThreshold = level2ApprovalThreshold; }
    public BigDecimal getLevel3ApprovalThreshold() { return level3ApprovalThreshold; }
    public void setLevel3ApprovalThreshold(BigDecimal level3ApprovalThreshold) { this.level3ApprovalThreshold = level3ApprovalThreshold; }
    public Integer getEscalationSlaDays() { return escalationSlaDays; }
    public void setEscalationSlaDays(Integer escalationSlaDays) { this.escalationSlaDays = escalationSlaDays; }
    public boolean isAutoRouteByThreshold() { return autoRouteByThreshold; }
    public void setAutoRouteByThreshold(boolean autoRouteByThreshold) { this.autoRouteByThreshold = autoRouteByThreshold; }
    public boolean isEmailAlertsEnabled() { return emailAlertsEnabled; }
    public void setEmailAlertsEnabled(boolean emailAlertsEnabled) { this.emailAlertsEnabled = emailAlertsEnabled; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
