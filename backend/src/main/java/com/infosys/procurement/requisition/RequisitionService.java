package com.infosys.procurement.requisition;

import com.infosys.procurement.audit.AuditLogService;
import com.infosys.procurement.audit.WorkflowNotificationService;
import com.infosys.procurement.auth.SecurityUtils;
import com.infosys.procurement.masterdata.DepartmentRepository;
import com.infosys.procurement.masterdata.ProcurementSetting;
import com.infosys.procurement.masterdata.ProcurementSettingService;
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
public class RequisitionService {
    private final RequisitionRepository repository;
    private DepartmentRepository departmentRepository;
    private ProcurementSettingService settingService;
    private AuditLogService auditLogService;
    private WorkflowNotificationService notificationService;

    public RequisitionService(RequisitionRepository repository) {
        this.repository = repository;
    }

    @Autowired(required = false)
    public void setDepartmentRepository(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @Autowired(required = false)
    public void setSettingService(ProcurementSettingService settingService) {
        this.settingService = settingService;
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
    public List<Requisition> list(String search, RequisitionStatus status, RequisitionPriority priority) {
        String q = (search == null || search.isBlank()) ? null : search.trim();
        List<Requisition> list = repository.findWithFilters(q, status, priority);
        for (Requisition r : list) {
            r.getItems().size();
            r.getApprovalHistory().size();
        }
        return list;
    }

    @Transactional(readOnly = true)
    public Requisition get(Long id) {
        Requisition req = repository.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Requisition not found with ID: " + id));
        req.getItems().size();
        req.getApprovalHistory().size();
        return req;
    }

    public synchronized String generateNextRequisitionNumber() {
        int year = Year.now().getValue();
        Long maxId = repository.findMaxId();
        long nextSeq = (maxId == null ? 0 : maxId) + 1;
        String candidate = String.format("PR-%d-%04d", year, nextSeq);
        while (repository.existsByRequisitionNumber(candidate)) {
            nextSeq++;
            candidate = String.format("PR-%d-%04d", year, nextSeq);
        }
        return candidate;
    }

    private int resolveRequiredApprovalLevels(Requisition req) {
        int levels = 1;
        if (settingService != null) {
            ProcurementSetting setting = settingService.getSettings();
            if (setting.isAutoRouteByThreshold() && req.getTotalAmount() != null) {
                if (req.getTotalAmount().compareTo(setting.getLevel3ApprovalThreshold()) >= 0) {
                    levels = 3;
                } else if (req.getTotalAmount().compareTo(setting.getLevel2ApprovalThreshold()) >= 0) {
                    levels = 2;
                }
            }
        }
        final int thresholdLevels = levels;
        if (departmentRepository != null && req.getDepartment() != null) {
            return departmentRepository.findByNameIgnoreCase(req.getDepartment().trim())
                .map(dept -> Math.min(3, Math.max(1, Math.max(thresholdLevels, dept.getApprovalLevels()))))
                .orElse(thresholdLevels);
        }
        return thresholdLevels;
    }

    public Requisition create(RequisitionRequest request) {
        validateRequest(request);

        LocalDate reqDate = request.requisitionDate() != null ? request.requisitionDate() : LocalDate.now();
        if (request.requiredDeliveryDate().isBefore(reqDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Required delivery date cannot be earlier than the requisition date (" + reqDate + ")");
        }

        String reqNumber = generateNextRequisitionNumber();
        RequisitionStatus initialStatus = request.status() != null ? request.status() : RequisitionStatus.DRAFT;

        Requisition requisition = new Requisition(
            reqNumber,
            request.requesterName().trim(),
            request.department().trim(),
            reqDate,
            request.requiredDeliveryDate(),
            request.priority() != null ? request.priority() : RequisitionPriority.MEDIUM,
            initialStatus,
            request.businessJustification().trim(),
            request.supplierId(),
            request.supplierName() != null ? request.supplierName().trim() : null
        );

        for (RequisitionItemRequest itemReq : request.items()) {
            RequisitionItem item = new RequisitionItem(
                requisition,
                itemReq.itemName().trim(),
                itemReq.description() != null ? itemReq.description().trim() : "",
                itemReq.quantity(),
                itemReq.unitOfMeasure().trim(),
                itemReq.estimatedUnitPrice()
            );
            requisition.addItem(item);
        }

        int requiredLevels = resolveRequiredApprovalLevels(requisition);
        requisition.setRequiredApprovalLevels(requiredLevels);
        requisition.setCurrentApprovalLevel(0);

        if (initialStatus == RequisitionStatus.SUBMITTED) {
            requisition.addApproval("CREATED", requisition.getRequesterName(), "Requisition created");
            requisition.addApproval("SUBMITTED", requisition.getRequesterName(),
                "Submitted for approval (" + requiredLevels + "-level authorization)");
        } else {
            requisition.addApproval("CREATED", requisition.getRequesterName(), "Requisition created as draft");
        }

        Requisition saved = repository.save(requisition);
        if (auditLogService != null) {
            auditLogService.record("REQUISITION", "CREATED", "Requisition", saved.getRequisitionNumber(),
                "Created requisition (" + saved.getStatus() + ", $" + saved.getTotalAmount() + ", L" + requiredLevels + ")");
        }
        if (notificationService != null && initialStatus == RequisitionStatus.SUBMITTED) {
            notificationService.notify("New Requisition Submitted",
                saved.getRequisitionNumber() + " from " + saved.getDepartment() + " ($" + saved.getTotalAmount() + ") awaits Level 1 approval.",
                "REQUISITION", "ROLE_APPROVER", saved.getRequisitionNumber());
        }
        return saved;
    }

    public Requisition update(Long id, RequisitionRequest request) {
        validateRequest(request);

        Requisition existing = get(id);
        if (existing.getStatus() == RequisitionStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot modify an already approved requisition.");
        }
        if (existing.getStatus() == RequisitionStatus.REJECTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot modify a rejected requisition. Please create a new requisition.");
        }

        LocalDate reqDate = request.requisitionDate() != null ? request.requisitionDate() : existing.getRequisitionDate();
        if (request.requiredDeliveryDate().isBefore(reqDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Required delivery date cannot be earlier than requisition date (" + reqDate + ")");
        }

        existing.setRequesterName(request.requesterName().trim());
        existing.setDepartment(request.department().trim());
        existing.setRequisitionDate(reqDate);
        existing.setRequiredDeliveryDate(request.requiredDeliveryDate());
        if (request.priority() != null) existing.setPriority(request.priority());
        existing.setBusinessJustification(request.businessJustification().trim());
        existing.setSupplierId(request.supplierId());
        existing.setSupplierName(request.supplierName() != null ? request.supplierName().trim() : null);

        existing.clearItems();
        for (RequisitionItemRequest itemReq : request.items()) {
            RequisitionItem item = new RequisitionItem(
                existing,
                itemReq.itemName().trim(),
                itemReq.description() != null ? itemReq.description().trim() : "",
                itemReq.quantity(),
                itemReq.unitOfMeasure().trim(),
                itemReq.estimatedUnitPrice()
            );
            existing.addItem(item);
        }

        existing.setRequiredApprovalLevels(resolveRequiredApprovalLevels(existing));

        if (request.status() != null && request.status() != existing.getStatus()) {
            existing.setStatus(request.status());
            existing.addApproval("STATUS_CHANGED", existing.getRequesterName(), "Status changed to " + request.status());
        } else {
            existing.addApproval("UPDATED", existing.getRequesterName(), "Requisition line items and details updated");
        }

        Requisition saved = repository.save(existing);
        if (auditLogService != null) {
            auditLogService.record("REQUISITION", "UPDATED", "Requisition", saved.getRequisitionNumber(),
                "Updated requisition details ($" + saved.getTotalAmount() + ")");
        }
        return saved;
    }

    public void delete(Long id) {
        Requisition existing = get(id);
        if (existing.getStatus() != RequisitionStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Only requisitions in DRAFT status can be deleted. Current status is " + existing.getStatus());
        }
        String num = existing.getRequisitionNumber();
        repository.delete(existing);
        if (auditLogService != null) {
            auditLogService.record("REQUISITION", "DELETED", "Requisition", num, "Deleted draft requisition");
        }
    }

    public Requisition submit(Long id, DecisionRequest decision) {
        Requisition existing = get(id);
        if (existing.getStatus() != RequisitionStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Only DRAFT requisitions can be submitted. Current status is " + existing.getStatus());
        }
        int requiredLevels = resolveRequiredApprovalLevels(existing);
        existing.setRequiredApprovalLevels(requiredLevels);
        existing.setCurrentApprovalLevel(0);
        existing.setStatus(RequisitionStatus.SUBMITTED);

        String fallbackActor = (decision != null && decision.actor() != null && !decision.actor().isBlank())
            ? decision.actor().trim() : existing.getRequesterName();
        String actor = SecurityUtils.getAuthenticatedActorName(fallbackActor);
        String comments = (decision != null && decision.comments() != null && !decision.comments().isBlank())
            ? decision.comments().trim()
            : "Submitted for " + requiredLevels + "-level approval routing";
        existing.addApproval("SUBMITTED", actor, comments);

        Requisition saved = repository.save(existing);
        if (auditLogService != null) {
            auditLogService.record("REQUISITION", "SUBMITTED", "Requisition", saved.getRequisitionNumber(),
                "Submitted requisition for " + requiredLevels + "-level approval ($" + saved.getTotalAmount() + ")");
        }
        if (notificationService != null) {
            notificationService.notify("Requisition Awaiting Approval",
                saved.getRequisitionNumber() + " (" + saved.getDepartment() + ") submitted for Level 1/" + requiredLevels + " approval.",
                "REQUISITION", "ROLE_APPROVER", saved.getRequisitionNumber());
        }
        return saved;
    }

    public Requisition approve(Long id, DecisionRequest decision) {
        Requisition existing = get(id);
        if (existing.getStatus() != RequisitionStatus.SUBMITTED && existing.getStatus() != RequisitionStatus.PENDING_APPROVAL) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Only SUBMITTED or PENDING_APPROVAL requisitions can be approved. Current status: " + existing.getStatus());
        }

        int required = Math.max(1, existing.getRequiredApprovalLevels());
        int nextLevel = existing.getCurrentApprovalLevel() + 1;

        String fallbackActor = (decision != null && decision.actor() != null && !decision.actor().isBlank())
            ? decision.actor().trim() : "Department Approver";
        String actor = SecurityUtils.getAuthenticatedActorName(fallbackActor);
        String baseComments = (decision != null && decision.comments() != null && !decision.comments().isBlank())
            ? decision.comments().trim() : "Purchase requisition verified and approved";

        if (nextLevel < required) {
            existing.setCurrentApprovalLevel(nextLevel);
            existing.setStatus(RequisitionStatus.PENDING_APPROVAL);
            existing.addApproval("LEVEL_" + nextLevel + "_APPROVED", actor,
                baseComments + " [Routed to Level " + (nextLevel + 1) + " of " + required + "]");

            Requisition saved = repository.save(existing);
            if (auditLogService != null) {
                auditLogService.record("REQUISITION", "LEVEL_" + nextLevel + "_APPROVED", "Requisition",
                    saved.getRequisitionNumber(),
                    "Approved Level " + nextLevel + "/" + required + "; routed to Level " + (nextLevel + 1));
            }
            if (notificationService != null) {
                notificationService.notify("Multi-Level Approval Required",
                    saved.getRequisitionNumber() + " cleared Level " + nextLevel + " and awaits Level " + (nextLevel + 1) + " approval.",
                    "REQUISITION", "ROLE_APPROVER", saved.getRequisitionNumber());
            }
            return saved;
        }

        existing.setCurrentApprovalLevel(required);
        existing.setStatus(RequisitionStatus.APPROVED);
        existing.setEscalated(false);
        existing.addApproval("APPROVED", actor, baseComments);

        Requisition saved = repository.save(existing);
        if (auditLogService != null) {
            auditLogService.record("REQUISITION", "APPROVED", "Requisition", saved.getRequisitionNumber(),
                "Final approval completed (Level " + required + "/" + required + ")");
        }
        if (notificationService != null) {
            notificationService.notify("Requisition Approved",
                saved.getRequisitionNumber() + " ($" + saved.getTotalAmount() + ") is fully approved and ready for PO generation.",
                "REQUISITION", "ROLE_PROCUREMENT", saved.getRequisitionNumber());
        }
        return saved;
    }

    public Requisition reject(Long id, DecisionRequest decision) {
        Requisition existing = get(id);
        if (existing.getStatus() != RequisitionStatus.SUBMITTED && existing.getStatus() != RequisitionStatus.PENDING_APPROVAL) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Only SUBMITTED or PENDING_APPROVAL requisitions can be rejected. Current status: " + existing.getStatus());
        }
        existing.setStatus(RequisitionStatus.REJECTED);
        existing.setEscalated(false);
        String fallbackActor = (decision != null && decision.actor() != null && !decision.actor().isBlank())
            ? decision.actor().trim() : "Department Approver";
        String actor = SecurityUtils.getAuthenticatedActorName(fallbackActor);
        String comments = (decision != null && decision.comments() != null && !decision.comments().isBlank())
            ? decision.comments().trim() : "Requisition rejected due to policy or budget constraints";
        existing.addApproval("REJECTED", actor, comments);

        Requisition saved = repository.save(existing);
        if (auditLogService != null) {
            auditLogService.record("REQUISITION", "REJECTED", "Requisition", saved.getRequisitionNumber(),
                "Rejected requisition: " + comments);
        }
        if (notificationService != null) {
            notificationService.notify("Requisition Rejected",
                saved.getRequisitionNumber() + " was rejected: " + comments,
                "REQUISITION", "ROLE_EMPLOYEE", saved.getRequisitionNumber());
        }
        return saved;
    }

    public Requisition escalate(Long id, DecisionRequest decision) {
        Requisition existing = get(id);
        if (existing.getStatus() != RequisitionStatus.SUBMITTED && existing.getStatus() != RequisitionStatus.PENDING_APPROVAL) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Only pending or submitted requisitions can be escalated.");
        }
        String actor = SecurityUtils.getAuthenticatedActorName(
            (decision != null && decision.actor() != null && !decision.actor().isBlank())
                ? decision.actor().trim() : existing.getRequesterName());
        String reason = (decision != null && decision.comments() != null && !decision.comments().isBlank())
            ? decision.comments().trim() : "Escalated due to SLA or urgent operational priority";

        existing.setEscalated(true);
        existing.setEscalationReason(reason);
        existing.addApproval("ESCALATED", actor, reason);

        Requisition saved = repository.save(existing);
        if (auditLogService != null) {
            auditLogService.record("REQUISITION", "ESCALATED", "Requisition", saved.getRequisitionNumber(),
                "Escalated workflow exception: " + reason);
        }
        if (notificationService != null) {
            notificationService.notify("Workflow Exception Escalated",
                saved.getRequisitionNumber() + " escalated by " + actor + ": " + reason,
                "REQUISITION", "ROLE_APPROVER", saved.getRequisitionNumber());
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Requisition> listExceptions() {
        LocalDate today = LocalDate.now();
        int slaDays = settingService != null ? settingService.getSettings().getEscalationSlaDays() : 5;
        LocalDate slaCutoff = today.minusDays(slaDays);

        List<Requisition> all = repository.findWithFilters(null, null, null);
        List<Requisition> exceptions = all.stream().filter(r -> {
            if (r.isEscalated()) return true;
            if (r.getStatus() == RequisitionStatus.REJECTED) return true;
            if (r.getStatus() == RequisitionStatus.SUBMITTED || r.getStatus() == RequisitionStatus.PENDING_APPROVAL) {
                if (r.getPriority() == RequisitionPriority.CRITICAL) return true;
                if (r.getRequiredDeliveryDate() != null && !r.getRequiredDeliveryDate().isAfter(today.plusDays(2))) return true;
                if (r.getRequisitionDate() != null && r.getRequisitionDate().isBefore(slaCutoff)) return true;
            }
            return false;
        }).collect(Collectors.toList());

        for (Requisition r : exceptions) {
            r.getItems().size();
            r.getApprovalHistory().size();
        }
        return exceptions;
    }

    @Transactional(readOnly = true)
    public RequisitionMetricsResponse getMetrics() {
        long total = repository.count();
        long draft = repository.countByStatus(RequisitionStatus.DRAFT);
        long pending = repository.countByStatus(RequisitionStatus.SUBMITTED) + repository.countByStatus(RequisitionStatus.PENDING_APPROVAL);
        long approved = repository.countByStatus(RequisitionStatus.APPROVED);
        long rejected = repository.countByStatus(RequisitionStatus.REJECTED);
        BigDecimal totalSpend = repository.sumTotalAmount();
        BigDecimal approvedSpend = repository.sumTotalAmountByStatus(RequisitionStatus.APPROVED);

        return new RequisitionMetricsResponse(total, draft, pending, approved, rejected, totalSpend, approvedSpend);
    }

    private void validateRequest(RequisitionRequest request) {
        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A requisition must contain at least one item.");
        }
        for (RequisitionItemRequest item : request.items()) {
            if (item.quantity() == null || item.quantity() < 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Item quantity must be a positive integer.");
            }
            if (item.estimatedUnitPrice() == null || item.estimatedUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Item estimated unit price cannot be negative.");
            }
        }
    }
}
