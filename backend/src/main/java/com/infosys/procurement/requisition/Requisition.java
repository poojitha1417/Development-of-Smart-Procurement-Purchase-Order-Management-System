package com.infosys.procurement.requisition;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "requisitions")
public class Requisition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "requisition_number", nullable = false, unique = true, length = 30)
    private String requisitionNumber;

    @Column(name = "requester_name", nullable = false, length = 150)
    private String requesterName;

    @Column(nullable = false, length = 100)
    private String department;

    @Column(name = "requisition_date", nullable = false)
    private LocalDate requisitionDate;

    @Column(name = "required_delivery_date", nullable = false)
    private LocalDate requiredDeliveryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequisitionPriority priority = RequisitionPriority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequisitionStatus status = RequisitionStatus.DRAFT;

    @Column(name = "business_justification", nullable = false, length = 1000)
    private String businessJustification;

    @Column(name = "supplier_id")
    private Long supplierId;

    @Column(name = "supplier_name", length = 150)
    private String supplierName;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "required_approval_levels", nullable = false)
    private Integer requiredApprovalLevels = 1;

    @Column(name = "current_approval_level", nullable = false)
    private Integer currentApprovalLevel = 0;

    @Column(nullable = false)
    private boolean escalated = false;

    @Column(name = "escalation_reason", length = 500)
    private String escalationReason;

    @OneToMany(mappedBy = "requisition", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JsonManagedReference
    private List<RequisitionItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "requisition", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("actionDate ASC")
    @JsonManagedReference
    private List<RequisitionApproval> approvalHistory = new ArrayList<>();

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    protected Requisition() {}

    public Requisition(String requisitionNumber, String requesterName, String department,
                       LocalDate requisitionDate, LocalDate requiredDeliveryDate,
                       RequisitionPriority priority, RequisitionStatus status,
                       String businessJustification, Long supplierId, String supplierName) {
        this.requisitionNumber = requisitionNumber;
        this.requesterName = requesterName;
        this.department = department;
        this.requisitionDate = requisitionDate == null ? LocalDate.now() : requisitionDate;
        this.requiredDeliveryDate = requiredDeliveryDate;
        this.priority = priority == null ? RequisitionPriority.MEDIUM : priority;
        this.status = status == null ? RequisitionStatus.DRAFT : status;
        this.businessJustification = businessJustification;
        this.supplierId = supplierId;
        this.supplierName = supplierName;
        this.totalAmount = BigDecimal.ZERO;
    }

    public void addItem(RequisitionItem item) {
        items.add(item);
        item.setRequisition(this);
        recalculateTotal();
    }

    public void removeItem(RequisitionItem item) {
        items.remove(item);
        item.setRequisition(null);
        recalculateTotal();
    }

    public void clearItems() {
        items.clear();
        totalAmount = BigDecimal.ZERO;
    }

    public void addApproval(String action, String actor, String comments) {
        RequisitionApproval approval = new RequisitionApproval(this, action, actor, comments);
        approvalHistory.add(approval);
    }

    public void recalculateTotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (RequisitionItem item : items) {
            if (item.getLineTotal() != null) {
                sum = sum.add(item.getLineTotal());
            }
        }
        this.totalAmount = sum.setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() { return id; }
    public String getRequisitionNumber() { return requisitionNumber; }
    public String getRequesterName() { return requesterName; }
    public void setRequesterName(String requesterName) { this.requesterName = requesterName; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public LocalDate getRequisitionDate() { return requisitionDate; }
    public void setRequisitionDate(LocalDate requisitionDate) { this.requisitionDate = requisitionDate; }
    public LocalDate getRequiredDeliveryDate() { return requiredDeliveryDate; }
    public void setRequiredDeliveryDate(LocalDate requiredDeliveryDate) { this.requiredDeliveryDate = requiredDeliveryDate; }
    public RequisitionPriority getPriority() { return priority; }
    public void setPriority(RequisitionPriority priority) { this.priority = priority; }
    public RequisitionStatus getStatus() { return status; }
    public void setStatus(RequisitionStatus status) { this.status = status; }
    public String getBusinessJustification() { return businessJustification; }
    public void setBusinessJustification(String businessJustification) { this.businessJustification = businessJustification; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public Integer getRequiredApprovalLevels() { return requiredApprovalLevels == null ? 1 : requiredApprovalLevels; }
    public void setRequiredApprovalLevels(Integer requiredApprovalLevels) { this.requiredApprovalLevels = requiredApprovalLevels; }
    public Integer getCurrentApprovalLevel() { return currentApprovalLevel == null ? 0 : currentApprovalLevel; }
    public void setCurrentApprovalLevel(Integer currentApprovalLevel) { this.currentApprovalLevel = currentApprovalLevel; }
    public boolean isEscalated() { return escalated; }
    public void setEscalated(boolean escalated) { this.escalated = escalated; }
    public String getEscalationReason() { return escalationReason; }
    public void setEscalationReason(String escalationReason) { this.escalationReason = escalationReason; }
    public List<RequisitionItem> getItems() { return items; }
    public List<RequisitionApproval> getApprovalHistory() { return approvalHistory; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
