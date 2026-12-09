package com.infosys.procurement.order;

import com.infosys.procurement.audit.AuditLogService;
import com.infosys.procurement.audit.WorkflowNotificationService;
import com.infosys.procurement.requisition.Requisition;
import com.infosys.procurement.requisition.RequisitionItem;
import com.infosys.procurement.requisition.RequisitionRepository;
import com.infosys.procurement.requisition.RequisitionStatus;
import com.infosys.procurement.supplier.Supplier;
import com.infosys.procurement.supplier.SupplierRepository;
import com.infosys.procurement.supplier.SupplierStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class PurchaseOrderService {
    private final PurchaseOrderRepository orderRepository;
    private final RequisitionRepository requisitionRepository;
    private final SupplierRepository supplierRepository;
    private AuditLogService auditLogService;
    private WorkflowNotificationService notificationService;

    public PurchaseOrderService(PurchaseOrderRepository orderRepository,
                                RequisitionRepository requisitionRepository,
                                SupplierRepository supplierRepository) {
        this.orderRepository = orderRepository;
        this.requisitionRepository = requisitionRepository;
        this.supplierRepository = supplierRepository;
    }

    @Autowired(required = false)
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Autowired(required = false)
    public void setNotificationService(WorkflowNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrder> list(String search, OrderStatus status) {
        String q = (search == null || search.isBlank()) ? null : search.trim();
        List<PurchaseOrder> list = orderRepository.findWithFilters(q, status);
        for (PurchaseOrder po : list) {
            po.getItems().size();
            po.getAuditHistory().size();
        }
        return list;
    }

    @Transactional(readOnly = true)
    public PurchaseOrder get(Long id) {
        PurchaseOrder po = orderRepository.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase Order not found with ID: " + id));
        po.getItems().size();
        po.getAuditHistory().size();
        return po;
    }

    public synchronized String generateNextOrderNumber() {
        int year = Year.now().getValue();
        Long maxId = orderRepository.findMaxId();
        long nextSeq = (maxId == null ? 0 : maxId) + 1;
        String candidate = String.format("PO-%d-%04d", year, nextSeq);
        while (orderRepository.existsByPurchaseOrderNumber(candidate)) {
            nextSeq++;
            candidate = String.format("PO-%d-%04d", year, nextSeq);
        }
        return candidate;
    }

    @Transactional(readOnly = true)
    public List<Requisition> getApprovedRequisitionsForOrdering() {
        List<Requisition> approvedList = requisitionRepository.findAll().stream()
            .filter(r -> r.getStatus() == RequisitionStatus.APPROVED)
            .filter(r -> !orderRepository.existsByRequisitionId(r.getId()))
            .collect(Collectors.toList());
        for (Requisition r : approvedList) {
            r.getItems().size();
        }
        return approvedList;
    }

    public PurchaseOrder createFromRequisition(Long requisitionId, CreateOrderFromRequisitionRequest request) {
        Requisition req = requisitionRepository.findById(requisitionId).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Requisition not found with ID: " + requisitionId));

        if (req.getStatus() != RequisitionStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Purchase Orders can only be generated from APPROVED requisitions. Current requisition status: " + req.getStatus());
        }

        if (orderRepository.existsByRequisitionId(requisitionId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "A purchase order already exists for Requisition " + req.getRequisitionNumber());
        }

        Long supplierId = request.supplierId() != null ? request.supplierId() : req.getSupplierId();
        if (supplierId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "A supplier is required to create a purchase order. Please select an active supplier.");
        }

        Supplier supplier = supplierRepository.findById(supplierId).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.BAD_REQUEST, "Supplier not found with ID: " + supplierId));

        if (supplier.getStatus() != SupplierStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Cannot issue a purchase order to an INACTIVE supplier: " + supplier.getName());
        }

        LocalDate orderDate = request.orderDate() != null ? request.orderDate() : LocalDate.now();
        if (request.expectedDeliveryDate().isBefore(orderDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Expected delivery date cannot be before the order date (" + orderDate + ")");
        }

        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "The approved requisition contains no line items to order.");
        }

        String poNumber = generateNextOrderNumber();
        OrderStatus initialStatus = request.status() != null ? request.status() : OrderStatus.ISSUED;

        PurchaseOrder po = new PurchaseOrder(
            poNumber,
            req.getId(),
            supplier.getId(),
            supplier.getName(),
            orderDate,
            request.expectedDeliveryDate(),
            initialStatus,
            request.paymentTerms(),
            request.deliveryAddress().trim(),
            request.notes() != null ? request.notes().trim() : ""
        );

        // Copy items from approved requisition
        for (RequisitionItem reqItem : req.getItems()) {
            PurchaseOrderItem poItem = new PurchaseOrderItem(
                po,
                reqItem.getId(),
                reqItem.getItemName(),
                reqItem.getDescription(),
                reqItem.getQuantity(),
                reqItem.getUnitOfMeasure(),
                reqItem.getEstimatedUnitPrice()
            );
            po.addItem(poItem);
        }

        po.setTaxAmount(request.taxAmount() != null ? request.taxAmount() : BigDecimal.ZERO);
        po.setShippingAmount(request.shippingAmount() != null ? request.shippingAmount() : BigDecimal.ZERO);
        po.recalculateTotals();

        String fallbackActor = (request.actor() != null && !request.actor().isBlank())
            ? request.actor().trim() : "Procurement Officer";
        String actor = com.infosys.procurement.auth.SecurityUtils.getAuthenticatedActorName(fallbackActor);

        po.addAudit("CREATED", null, OrderStatus.DRAFT.name(), actor,
            "Purchase order created from approved Requisition " + req.getRequisitionNumber());

        if (initialStatus == OrderStatus.ISSUED) {
            po.addAudit("STATUS_CHANGE", OrderStatus.DRAFT.name(), OrderStatus.ISSUED.name(), actor,
                "Purchase order officially issued to supplier " + supplier.getName());
        }

        PurchaseOrder saved = orderRepository.save(po);
        if (auditLogService != null) {
            auditLogService.record("PURCHASE_ORDER", "CREATED", "PurchaseOrder", saved.getPurchaseOrderNumber(),
                "Generated PO from " + req.getRequisitionNumber() + " for " + supplier.getName() + " ($" + saved.getGrandTotal() + ")");
        }
        if (notificationService != null) {
            notificationService.notify("Purchase Order Generated",
                saved.getPurchaseOrderNumber() + " (" + saved.getStatus() + ") issued to " + supplier.getName() + " for $" + saved.getGrandTotal() + ".",
                "PURCHASE_ORDER", "ALL", saved.getPurchaseOrderNumber());
        }
        return saved;
    }

    public PurchaseOrder update(Long id, UpdateOrderRequest request) {
        PurchaseOrder existing = get(id);

        if (existing.getStatus() == OrderStatus.RECEIVED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Cannot modify an order that has already been fully RECEIVED.");
        }
        if (existing.getStatus() == OrderStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Cannot modify a CANCELLED purchase order.");
        }

        if (request.expectedDeliveryDate().isBefore(existing.getOrderDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Expected delivery date cannot be before the order date (" + existing.getOrderDate() + ")");
        }

        existing.setExpectedDeliveryDate(request.expectedDeliveryDate());
        if (request.paymentTerms() != null && !request.paymentTerms().isBlank()) {
            existing.setPaymentTerms(request.paymentTerms().trim());
        }
        if (request.deliveryAddress() != null && !request.deliveryAddress().isBlank()) {
            existing.setDeliveryAddress(request.deliveryAddress().trim());
        }
        if (request.notes() != null) {
            existing.setNotes(request.notes().trim());
        }
        if (request.taxAmount() != null) {
            existing.setTaxAmount(request.taxAmount());
        }
        if (request.shippingAmount() != null) {
            existing.setShippingAmount(request.shippingAmount());
        }

        existing.recalculateTotals();

        String fallbackActor = (request.actor() != null && !request.actor().isBlank())
            ? request.actor().trim() : "Procurement Specialist";
        String actor = com.infosys.procurement.auth.SecurityUtils.getAuthenticatedActorName(fallbackActor);

        existing.addAudit("UPDATED", existing.getStatus().name(), existing.getStatus().name(), actor,
            "Order delivery terms and amounts updated");

        return orderRepository.save(existing);
    }

    public PurchaseOrder changeStatus(Long id, OrderStatusChangeRequest request) {
        PurchaseOrder existing = get(id);
        OrderStatus current = existing.getStatus();
        OrderStatus target = request.status();

        if (current == target) {
            return existing;
        }

        if (current == OrderStatus.RECEIVED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Purchase order is fully RECEIVED. No further status changes are permitted.");
        }
        if (current == OrderStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Purchase order is CANCELLED. No further status changes are permitted.");
        }

        // Validate allowed workflow transitions:
        // DRAFT -> ISSUED, CANCELLED
        // ISSUED -> ACKNOWLEDGED, CANCELLED
        // ACKNOWLEDGED -> PARTIALLY_RECEIVED, RECEIVED, CANCELLED
        // PARTIALLY_RECEIVED -> RECEIVED, CANCELLED
        boolean validTransition = false;
        switch (current) {
            case DRAFT -> validTransition = (target == OrderStatus.ISSUED || target == OrderStatus.CANCELLED);
            case ISSUED -> validTransition = (target == OrderStatus.ACKNOWLEDGED || target == OrderStatus.CANCELLED);
            case ACKNOWLEDGED -> validTransition = (target == OrderStatus.PARTIALLY_RECEIVED || target == OrderStatus.RECEIVED || target == OrderStatus.CANCELLED);
            case PARTIALLY_RECEIVED -> validTransition = (target == OrderStatus.RECEIVED || target == OrderStatus.CANCELLED);
            default -> validTransition = false;
        }

        if (!validTransition) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                String.format("Invalid status transition from %s to %s", current, target));
        }

        String fallbackActor = (request.actor() != null && !request.actor().isBlank())
            ? request.actor().trim() : "Procurement Authority";
        String actor = com.infosys.procurement.auth.SecurityUtils.getAuthenticatedActorName(fallbackActor);
        String comments = (request.comments() != null && !request.comments().isBlank())
            ? request.comments().trim() : "Status updated to " + target;

        existing.addAudit("STATUS_CHANGE", current.name(), target.name(), actor, comments);
        existing.setStatus(target);

        PurchaseOrder saved = orderRepository.save(existing);
        if (auditLogService != null) {
            auditLogService.record("PURCHASE_ORDER", "STATUS_" + target.name(), "PurchaseOrder", saved.getPurchaseOrderNumber(),
                "Order transitioned " + current + " -> " + target + " (" + comments + ")");
        }
        if (notificationService != null) {
            notificationService.notify("Purchase Order " + target.name().replace('_', ' '),
                saved.getPurchaseOrderNumber() + " transitioned from " + current + " to " + target + ".",
                "PURCHASE_ORDER", "ALL", saved.getPurchaseOrderNumber());
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public OrderMetricsResponse getMetrics() {
        long total = orderRepository.count();
        long draft = orderRepository.countByStatus(OrderStatus.DRAFT);
        long issued = orderRepository.countByStatus(OrderStatus.ISSUED);
        long ack = orderRepository.countByStatus(OrderStatus.ACKNOWLEDGED);
        long partRec = orderRepository.countByStatus(OrderStatus.PARTIALLY_RECEIVED);
        long received = orderRepository.countByStatus(OrderStatus.RECEIVED);
        long cancelled = orderRepository.countByStatus(OrderStatus.CANCELLED);
        BigDecimal totalCommitted = orderRepository.sumTotalCommittedSpend();
        BigDecimal receivedSpend = orderRepository.sumReceivedSpend();

        return new OrderMetricsResponse(total, draft, issued, ack, partRec, received, cancelled, totalCommitted, receivedSpend);
    }
}
