package com.infosys.procurement.order;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "purchase_order_number", nullable = false, unique = true, length = 30)
    private String purchaseOrderNumber;

    @Column(name = "requisition_id", unique = true)
    private Long requisitionId;

    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;

    @Column(name = "supplier_name", nullable = false, length = 150)
    private String supplierName;

    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @Column(name = "expected_delivery_date", nullable = false)
    private LocalDate expectedDeliveryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status = OrderStatus.DRAFT;

    @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "shipping_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal shippingAmount = BigDecimal.ZERO;

    @Column(name = "grand_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal grandTotal = BigDecimal.ZERO;

    @Column(name = "payment_terms", nullable = false, length = 100)
    private String paymentTerms = "Net 30";

    @Column(name = "delivery_address", nullable = false, length = 500)
    private String deliveryAddress;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JsonManagedReference
    private List<PurchaseOrderItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("actionDate ASC")
    @JsonManagedReference
    private List<PurchaseOrderAudit> auditHistory = new ArrayList<>();

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    protected PurchaseOrder() {}

    public PurchaseOrder(String purchaseOrderNumber, Long requisitionId, Long supplierId,
                         String supplierName, LocalDate orderDate, LocalDate expectedDeliveryDate,
                         OrderStatus status, String paymentTerms, String deliveryAddress, String notes) {
        this.purchaseOrderNumber = purchaseOrderNumber;
        this.requisitionId = requisitionId;
        this.supplierId = supplierId;
        this.supplierName = supplierName;
        this.orderDate = orderDate == null ? LocalDate.now() : orderDate;
        this.expectedDeliveryDate = expectedDeliveryDate;
        this.status = status == null ? OrderStatus.DRAFT : status;
        this.paymentTerms = (paymentTerms == null || paymentTerms.isBlank()) ? "Net 30" : paymentTerms;
        this.deliveryAddress = deliveryAddress;
        this.notes = notes;
        this.subtotal = BigDecimal.ZERO;
        this.taxAmount = BigDecimal.ZERO;
        this.shippingAmount = BigDecimal.ZERO;
        this.grandTotal = BigDecimal.ZERO;
    }

    public void addItem(PurchaseOrderItem item) {
        items.add(item);
        item.setPurchaseOrder(this);
        recalculateTotals();
    }

    public void removeItem(PurchaseOrderItem item) {
        items.remove(item);
        item.setPurchaseOrder(null);
        recalculateTotals();
    }

    public void clearItems() {
        items.clear();
        this.subtotal = BigDecimal.ZERO;
        this.grandTotal = (taxAmount == null ? BigDecimal.ZERO : taxAmount)
            .add(shippingAmount == null ? BigDecimal.ZERO : shippingAmount);
    }

    public void addAudit(String action, String fromStatus, String toStatus, String actor, String comments) {
        PurchaseOrderAudit audit = new PurchaseOrderAudit(this, action, fromStatus, toStatus, actor, comments);
        auditHistory.add(audit);
    }

    public void recalculateTotals() {
        BigDecimal sum = BigDecimal.ZERO;
        for (PurchaseOrderItem item : items) {
            if (item.getLineTotal() != null) {
                sum = sum.add(item.getLineTotal());
            }
        }
        this.subtotal = sum.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = this.taxAmount == null ? BigDecimal.ZERO : this.taxAmount;
        BigDecimal shipping = this.shippingAmount == null ? BigDecimal.ZERO : this.shippingAmount;
        this.grandTotal = this.subtotal.add(tax).add(shipping).setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() { return id; }
    public String getPurchaseOrderNumber() { return purchaseOrderNumber; }
    public Long getRequisitionId() { return requisitionId; }
    public void setRequisitionId(Long requisitionId) { this.requisitionId = requisitionId; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public LocalDate getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDate orderDate) { this.orderDate = orderDate; }
    public LocalDate getExpectedDeliveryDate() { return expectedDeliveryDate; }
    public void setExpectedDeliveryDate(LocalDate expectedDeliveryDate) { this.expectedDeliveryDate = expectedDeliveryDate; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getTaxAmount() { return taxAmount; }
    public void setTaxAmount(BigDecimal taxAmount) {
        this.taxAmount = taxAmount == null ? BigDecimal.ZERO : taxAmount.setScale(2, RoundingMode.HALF_UP);
        recalculateTotals();
    }
    public BigDecimal getShippingAmount() { return shippingAmount; }
    public void setShippingAmount(BigDecimal shippingAmount) {
        this.shippingAmount = shippingAmount == null ? BigDecimal.ZERO : shippingAmount.setScale(2, RoundingMode.HALF_UP);
        recalculateTotals();
    }
    public BigDecimal getGrandTotal() { return grandTotal; }
    public String getPaymentTerms() { return paymentTerms; }
    public void setPaymentTerms(String paymentTerms) { this.paymentTerms = paymentTerms; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public List<PurchaseOrderItem> getItems() { return items; }
    public List<PurchaseOrderAudit> getAuditHistory() { return auditHistory; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
