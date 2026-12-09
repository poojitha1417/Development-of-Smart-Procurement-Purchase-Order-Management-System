package com.infosys.procurement.supplier;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {
    private final SupplierService service;

    public SupplierController(SupplierService service) {
        this.service = service;
    }

    @GetMapping
    public List<Supplier> list(@RequestParam(required = false) String search) {
        return service.list(search);
    }

    @GetMapping("/performance")
    public List<SupplierPerformanceResponse> performance() {
        return service.getPerformanceReport();
    }

    @GetMapping("/{id}")
    public Supplier get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Supplier create(@Valid @RequestBody SupplierRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public Supplier update(@PathVariable Long id, @Valid @RequestBody SupplierRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public Supplier changeStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        SupplierStatus status;
        try {
            status = SupplierStatus.valueOf(body.getOrDefault("status", "").toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Status must be ACTIVE or INACTIVE");
        }
        return service.changeStatus(id, status);
    }
}
