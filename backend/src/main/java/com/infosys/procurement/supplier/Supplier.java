package com.infosys.procurement.supplier;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "suppliers")
public class Supplier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "supplier_code", nullable = false, unique = true, length = 30)
    private String supplierCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(length = 500)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private SupplierStatus status = SupplierStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "compliance_status", nullable = false, length = 20)
    private ComplianceStatus complianceStatus = ComplianceStatus.COMPLIANT;

    @Column(name = "performance_rating", nullable = false, precision = 3, scale = 2)
    private BigDecimal performanceRating = new BigDecimal("4.50");

    @Column(name = "tax_id", length = 60)
    private String taxId;

    @Column(name = "compliance_notes", length = 500)
    private String complianceNotes;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    protected Supplier() {}

    public Supplier(String supplierCode, String name, String email, String phone,
                    String category, String address, SupplierStatus status) {
        this.supplierCode = supplierCode;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.category = category;
        this.address = address;
        this.status = status == null ? SupplierStatus.ACTIVE : status;
        this.complianceStatus = ComplianceStatus.COMPLIANT;
        this.performanceRating = new BigDecimal("4.50");
    }

    public Long getId() { return id; }
    public String getSupplierCode() { return supplierCode; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getCategory() { return category; }
    public String getAddress() { return address; }
    public SupplierStatus getStatus() { return status; }
    public ComplianceStatus getComplianceStatus() { return complianceStatus; }
    public BigDecimal getPerformanceRating() { return performanceRating; }
    public String getTaxId() { return taxId; }
    public String getComplianceNotes() { return complianceNotes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void updateFrom(SupplierRequest request) {
        this.supplierCode = request.supplierCode().trim();
        this.name = request.name().trim();
        this.email = request.email().trim().toLowerCase();
        this.phone = request.phone();
        this.category = request.category().trim();
        this.address = request.address();
        this.status = request.status() == null ? SupplierStatus.ACTIVE : request.status();
        if (request.complianceStatus() != null) {
            this.complianceStatus = request.complianceStatus();
        }
        if (request.performanceRating() != null) {
            this.performanceRating = request.performanceRating();
        }
        if (request.taxId() != null) {
            this.taxId = request.taxId().trim();
        }
        if (request.complianceNotes() != null) {
            this.complianceNotes = request.complianceNotes().trim();
        }
    }

    public void setStatus(SupplierStatus status) { this.status = status; }
    public void setComplianceStatus(ComplianceStatus complianceStatus) { this.complianceStatus = complianceStatus; }
    public void setPerformanceRating(BigDecimal performanceRating) { this.performanceRating = performanceRating; }
    public void setTaxId(String taxId) { this.taxId = taxId; }
    public void setComplianceNotes(String complianceNotes) { this.complianceNotes = complianceNotes; }
}
