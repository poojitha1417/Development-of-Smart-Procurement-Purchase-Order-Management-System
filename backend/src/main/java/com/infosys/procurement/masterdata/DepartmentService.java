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
public class DepartmentService {

    private final DepartmentRepository repository;
    private AuditLogService auditLogService;

    public DepartmentService(DepartmentRepository repository) {
        this.repository = repository;
    }

    @Autowired(required = false)
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<Department> list() {
        return repository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public Department get(Long id) {
        return repository.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
    }

    public Department create(DepartmentRequest req) {
        String code = req.code().trim().toUpperCase();
        String name = req.name().trim();
        if (repository.existsByCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Department code already exists");
        }
        if (repository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Department name already exists");
        }
        Department dept = new Department(
            code,
            name,
            req.costCenter().trim(),
            req.managerName().trim(),
            req.managerEmail() != null ? req.managerEmail().trim().toLowerCase() : null,
            req.annualBudget(),
            req.approvalLevels(),
            req.active() == null || req.active()
        );
        Department saved = repository.save(dept);
        if (auditLogService != null) {
            auditLogService.record("DEPARTMENT", "CREATED", "Department", saved.getCode(),
                "Created department " + saved.getName() + " (Budget: $" + saved.getAnnualBudget() + ")");
        }
        return saved;
    }

    public Department update(Long id, DepartmentRequest req) {
        Department dept = get(id);
        String code = req.code().trim().toUpperCase();
        String name = req.name().trim();
        if (repository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Department code already exists");
        }
        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Department name already exists");
        }
        dept.setCode(code);
        dept.setName(name);
        dept.setCostCenter(req.costCenter().trim());
        dept.setManagerName(req.managerName().trim());
        dept.setManagerEmail(req.managerEmail() != null ? req.managerEmail().trim().toLowerCase() : null);
        dept.setAnnualBudget(req.annualBudget());
        dept.setApprovalLevels(req.approvalLevels());
        if (req.active() != null) dept.setActive(req.active());

        Department saved = repository.save(dept);
        if (auditLogService != null) {
            auditLogService.record("DEPARTMENT", "UPDATED", "Department", saved.getCode(),
                "Updated department " + saved.getName() + " (Approval levels: " + saved.getApprovalLevels() + ")");
        }
        return saved;
    }

    public Department changeStatus(Long id, boolean active) {
        Department dept = get(id);
        dept.setActive(active);
        Department saved = repository.save(dept);
        if (auditLogService != null) {
            auditLogService.record("DEPARTMENT", active ? "ACTIVATED" : "DEACTIVATED", "Department", saved.getCode(),
                "Department " + saved.getName() + " marked " + (active ? "ACTIVE" : "INACTIVE"));
        }
        return saved;
    }
}
