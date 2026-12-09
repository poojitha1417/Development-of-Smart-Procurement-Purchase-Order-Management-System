package com.infosys.procurement.masterdata;

import com.infosys.procurement.audit.AuditLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class ProcurementSettingService {

    private final ProcurementSettingRepository repository;
    private AuditLogService auditLogService;

    public ProcurementSettingService(ProcurementSettingRepository repository) {
        this.repository = repository;
    }

    @Autowired(required = false)
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    public ProcurementSetting getSettings() {
        return repository.findById(1L).orElseGet(() -> {
            ProcurementSetting defaults = new ProcurementSetting();
            defaults.setId(1L);
            return repository.save(defaults);
        });
    }

    public ProcurementSetting updateSettings(ProcurementSettingRequest req) {
        if (req.level3ApprovalThreshold().compareTo(req.level2ApprovalThreshold()) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Level 3 approval threshold must be greater than or equal to Level 2 threshold");
        }
        ProcurementSetting setting = getSettings();
        setting.setOrganizationName(req.organizationName().trim());
        setting.setCurrencyCode(req.currencyCode().trim().toUpperCase());
        setting.setDefaultTaxRate(req.defaultTaxRate());
        setting.setDefaultShippingAmount(req.defaultShippingAmount());
        setting.setLevel2ApprovalThreshold(req.level2ApprovalThreshold());
        setting.setLevel3ApprovalThreshold(req.level3ApprovalThreshold());
        setting.setEscalationSlaDays(req.escalationSlaDays());
        setting.setAutoRouteByThreshold(req.autoRouteByThreshold());
        setting.setEmailAlertsEnabled(req.emailAlertsEnabled());

        ProcurementSetting saved = repository.save(setting);
        if (auditLogService != null) {
            auditLogService.record("SETTINGS", "UPDATED", "ProcurementSetting", "1",
                "Updated workflow thresholds (L2: $" + saved.getLevel2ApprovalThreshold()
                    + ", L3: $" + saved.getLevel3ApprovalThreshold() + ", SLA: " + saved.getEscalationSlaDays() + "d)");
        }
        return saved;
    }
}
