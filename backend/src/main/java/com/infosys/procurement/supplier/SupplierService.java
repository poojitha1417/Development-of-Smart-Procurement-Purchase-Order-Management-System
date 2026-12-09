package com.infosys.procurement.supplier;

import com.infosys.procurement.audit.AuditLogService;
import com.infosys.procurement.order.OrderStatus;
import com.infosys.procurement.order.PurchaseOrder;
import com.infosys.procurement.order.PurchaseOrderRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class SupplierService {
    private final SupplierRepository repository;
    private PurchaseOrderRepository purchaseOrderRepository;
    private AuditLogService auditLogService;

    public SupplierService(SupplierRepository repository) {
        this.repository = repository;
    }

    @Autowired(required = false)
    public void setPurchaseOrderRepository(PurchaseOrderRepository purchaseOrderRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
    }

    @Autowired(required = false)
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<Supplier> list(String search) {
        if (search == null || search.isBlank()) return repository.findAll();
        String q = search.trim();
        return repository.findByNameContainingIgnoreCaseOrSupplierCodeContainingIgnoreCaseOrEmailContainingIgnoreCase(q, q, q);
    }

    @Transactional(readOnly = true)
    public Supplier get(Long id) {
        return repository.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"));
    }

    public Supplier create(SupplierRequest request) {
        String code = request.supplierCode().trim();
        String email = request.email().trim().toLowerCase();
        if (repository.existsBySupplierCodeIgnoreCase(code))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Supplier code already exists");
        if (repository.existsByEmailIgnoreCase(email))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Supplier email already exists");
        Supplier supplier = new Supplier(code, request.name().trim(), email, request.phone(),
            request.category().trim(), request.address(),
            request.status() == null ? SupplierStatus.ACTIVE : request.status());
        if (request.complianceStatus() != null) supplier.setComplianceStatus(request.complianceStatus());
        if (request.performanceRating() != null) supplier.setPerformanceRating(request.performanceRating());
        if (request.taxId() != null) supplier.setTaxId(request.taxId().trim());
        if (request.complianceNotes() != null) supplier.setComplianceNotes(request.complianceNotes().trim());

        Supplier saved = repository.save(supplier);
        if (auditLogService != null) {
            auditLogService.record("SUPPLIER", "CREATED", "Supplier", saved.getSupplierCode(),
                "Onboarded supplier " + saved.getName() + " (" + saved.getCategory() + ")");
        }
        return saved;
    }

    public Supplier update(Long id, SupplierRequest request) {
        Supplier supplier = get(id);
        if (repository.existsBySupplierCodeIgnoreCaseAndIdNot(request.supplierCode().trim(), id))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Supplier code already exists");
        if (repository.existsByEmailIgnoreCaseAndIdNot(request.email().trim(), id))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Supplier email already exists");
        supplier.updateFrom(request);
        Supplier saved = repository.save(supplier);
        if (auditLogService != null) {
            auditLogService.record("SUPPLIER", "UPDATED", "Supplier", saved.getSupplierCode(),
                "Updated supplier profile & compliance for " + saved.getName());
        }
        return saved;
    }

    public Supplier changeStatus(Long id, SupplierStatus status) {
        if (status == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status is required");
        Supplier supplier = get(id);
        supplier.setStatus(status);
        Supplier saved = repository.save(supplier);
        if (auditLogService != null) {
            auditLogService.record("SUPPLIER", "STATUS_CHANGED", "Supplier", saved.getSupplierCode(),
                "Changed supplier " + saved.getName() + " status to " + status);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<SupplierPerformanceResponse> getPerformanceReport() {
        List<Supplier> suppliers = repository.findAll();
        List<PurchaseOrder> orders = purchaseOrderRepository != null ? purchaseOrderRepository.findAll() : List.of();
        Map<Long, List<PurchaseOrder>> bySupplier = orders.stream()
            .filter(po -> po.getSupplierId() != null)
            .collect(Collectors.groupingBy(PurchaseOrder::getSupplierId));

        return suppliers.stream().map(s -> {
            List<PurchaseOrder> sOrders = bySupplier.getOrDefault(s.getId(), List.of());
            long total = sOrders.size();
            long fulfilled = sOrders.stream().filter(po -> po.getStatus() == OrderStatus.RECEIVED).count();
            long cancelled = sOrders.stream().filter(po -> po.getStatus() == OrderStatus.CANCELLED).count();
            long active = total - fulfilled - cancelled;
            long nonCancelled = total - cancelled;
            double rate = nonCancelled > 0 ? Math.round((fulfilled * 1000.0) / nonCancelled) / 10.0 : 100.0;
            BigDecimal spend = sOrders.stream()
                .filter(po -> po.getStatus() != OrderStatus.CANCELLED)
                .map(po -> po.getGrandTotal() != null ? po.getGrandTotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            return new SupplierPerformanceResponse(
                s.getId(),
                s.getSupplierCode(),
                s.getName(),
                s.getCategory(),
                s.getStatus(),
                s.getComplianceStatus(),
                s.getPerformanceRating(),
                total,
                fulfilled,
                active,
                cancelled,
                rate,
                spend
            );
        }).collect(Collectors.toList());
    }
}
