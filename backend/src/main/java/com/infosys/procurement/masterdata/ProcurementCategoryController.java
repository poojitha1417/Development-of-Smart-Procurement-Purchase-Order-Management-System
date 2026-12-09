package com.infosys.procurement.masterdata;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/categories")
public class ProcurementCategoryController {

    private final ProcurementCategoryService service;

    public ProcurementCategoryController(ProcurementCategoryService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProcurementCategory> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProcurementCategory create(@Valid @RequestBody ProcurementCategoryRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public ProcurementCategory update(@PathVariable Long id, @Valid @RequestBody ProcurementCategoryRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public ProcurementCategory changeStatus(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        Boolean active = body.get("active");
        if (active == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Field 'active' is required");
        }
        return service.changeStatus(id, active);
    }
}
