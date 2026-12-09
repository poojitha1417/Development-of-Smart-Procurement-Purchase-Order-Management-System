package com.infosys.procurement.requisition;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/requisitions")
public class RequisitionController {
    private final RequisitionService service;

    public RequisitionController(RequisitionService service) {
        this.service = service;
    }

    @GetMapping
    public List<Requisition> list(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) RequisitionStatus status,
        @RequestParam(required = false) RequisitionPriority priority
    ) {
        return service.list(search, status, priority);
    }

    @GetMapping("/metrics")
    public RequisitionMetricsResponse getMetrics() {
        return service.getMetrics();
    }

    @GetMapping("/next-number")
    public Map<String, String> getNextNumber() {
        return Map.of("nextNumber", service.generateNextRequisitionNumber());
    }

    @GetMapping("/exceptions")
    public List<Requisition> listExceptions() {
        return service.listExceptions();
    }

    @GetMapping("/{id}")
    public Requisition get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Requisition create(@Valid @RequestBody RequisitionRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public Requisition update(@PathVariable Long id, @Valid @RequestBody RequisitionRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/{id}/submit")
    public Requisition submit(@PathVariable Long id, @RequestBody(required = false) DecisionRequest decision) {
        return service.submit(id, decision);
    }

    @PostMapping("/{id}/approve")
    public Requisition approve(@PathVariable Long id, @RequestBody(required = false) DecisionRequest decision) {
        return service.approve(id, decision);
    }

    @PostMapping("/{id}/reject")
    public Requisition reject(@PathVariable Long id, @RequestBody(required = false) DecisionRequest decision) {
        return service.reject(id, decision);
    }

    @PostMapping("/{id}/escalate")
    public Requisition escalate(@PathVariable Long id, @RequestBody(required = false) DecisionRequest decision) {
        return service.escalate(id, decision);
    }
}
