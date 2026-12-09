package com.infosys.procurement.order;

import com.infosys.procurement.requisition.Requisition;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {
    private final PurchaseOrderService service;

    public PurchaseOrderController(PurchaseOrderService service) {
        this.service = service;
    }

    @GetMapping
    public List<PurchaseOrder> list(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) OrderStatus status
    ) {
        return service.list(search, status);
    }

    @GetMapping("/metrics")
    public OrderMetricsResponse getMetrics() {
        return service.getMetrics();
    }

    @GetMapping("/next-number")
    public Map<String, String> getNextNumber() {
        return Map.of("nextNumber", service.generateNextOrderNumber());
    }

    @GetMapping("/approved-requisitions")
    public List<Requisition> getApprovedRequisitions() {
        return service.getApprovedRequisitionsForOrdering();
    }

    @GetMapping("/{id}")
    public PurchaseOrder get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/from-requisition/{requisitionId}")
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrder createFromRequisition(
        @PathVariable Long requisitionId,
        @Valid @RequestBody CreateOrderFromRequisitionRequest request
    ) {
        return service.createFromRequisition(requisitionId, request);
    }

    @PutMapping("/{id}")
    public PurchaseOrder update(
        @PathVariable Long id,
        @Valid @RequestBody UpdateOrderRequest request
    ) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public PurchaseOrder changeStatus(
        @PathVariable Long id,
        @Valid @RequestBody OrderStatusChangeRequest request
    ) {
        return service.changeStatus(id, request);
    }
}
