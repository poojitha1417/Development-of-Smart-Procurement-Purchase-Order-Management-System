package com.infosys.procurement.requisition;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Entity
@Table(name = "requisition_items")
public class RequisitionItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requisition_id", nullable = false)
    @JsonBackReference
    private Requisition requisition;

    @Column(name = "item_name", nullable = false, length = 200)
    private String itemName;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "unit_of_measure", nullable = false, length = 50)
    private String unitOfMeasure;

    @Column(name = "estimated_unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedUnitPrice;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    protected RequisitionItem() {}

    public RequisitionItem(Requisition requisition, String itemName, String description,
                           Integer quantity, String unitOfMeasure, BigDecimal estimatedUnitPrice) {
        this.requisition = requisition;
        this.itemName = itemName;
        this.description = description;
        this.quantity = quantity;
        this.unitOfMeasure = unitOfMeasure;
        this.estimatedUnitPrice = estimatedUnitPrice == null ? BigDecimal.ZERO : estimatedUnitPrice.setScale(2, RoundingMode.HALF_UP);
        this.lineTotal = calculateLineTotal();
    }

    public BigDecimal calculateLineTotal() {
        if (quantity == null || estimatedUnitPrice == null) return BigDecimal.ZERO;
        return estimatedUnitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }

    public void updateDetails(String itemName, String description, Integer quantity,
                              String unitOfMeasure, BigDecimal estimatedUnitPrice) {
        this.itemName = itemName;
        this.description = description;
        this.quantity = quantity;
        this.unitOfMeasure = unitOfMeasure;
        this.estimatedUnitPrice = estimatedUnitPrice == null ? BigDecimal.ZERO : estimatedUnitPrice.setScale(2, RoundingMode.HALF_UP);
        this.lineTotal = calculateLineTotal();
    }

    public Long getId() { return id; }
    public Requisition getRequisition() { return requisition; }
    public void setRequisition(Requisition requisition) { this.requisition = requisition; }
    public String getItemName() { return itemName; }
    public String getDescription() { return description; }
    public Integer getQuantity() { return quantity; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public BigDecimal getEstimatedUnitPrice() { return estimatedUnitPrice; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
