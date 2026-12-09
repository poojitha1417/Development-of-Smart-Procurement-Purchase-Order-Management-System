package com.infosys.procurement.masterdata;

import com.infosys.procurement.audit.AuditLogService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class ProcurementCategoryService {

    private final ProcurementCategoryRepository repository;
    private AuditLogService auditLogService;

    public ProcurementCategoryService(ProcurementCategoryRepository repository) {
        this.repository = repository;
    }

    @Autowired(required = false)
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<ProcurementCategory> list() {
        return repository.findAllByOrderByNameAsc();
    }

    public ProcurementCategory create(ProcurementCategoryRequest req) {
        String code = req.code().trim().toUpperCase();
        String name = req.name().trim();
        if (repository.existsByCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category code already exists");
        }
        if (repository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category name already exists");
        }
        ProcurementCategory cat = new ProcurementCategory(
            code,
            name,
            req.description() != null ? req.description().trim() : "",
            req.defaultApprovalLevel(),
            req.active() == null || req.active()
        );
        ProcurementCategory saved = repository.save(cat);
        if (auditLogService != null) {
            auditLogService.record("CATEGORY", "CREATED", "ProcurementCategory", saved.getCode(),
                "Created category " + saved.getName());
        }
        return saved;
    }

    public ProcurementCategory update(Long id, ProcurementCategoryRequest req) {
        ProcurementCategory cat = repository.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
        String code = req.code().trim().toUpperCase();
        String name = req.name().trim();
        if (repository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category code already exists");
        }
        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category name already exists");
        }
        cat.setCode(code);
        cat.setName(name);
        cat.setDescription(req.description() != null ? req.description().trim() : "");
        cat.setDefaultApprovalLevel(req.defaultApprovalLevel());
        if (req.active() != null) cat.setActive(req.active());

        ProcurementCategory saved = repository.save(cat);
        if (auditLogService != null) {
            auditLogService.record("CATEGORY", "UPDATED", "ProcurementCategory", saved.getCode(),
                "Updated category " + saved.getName());
        }
        return saved;
    }

    public ProcurementCategory changeStatus(Long id, boolean active) {
        ProcurementCategory cat = repository.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
        cat.setActive(active);
        return repository.save(cat);
    }
}
