package com.infosys.procurement.masterdata;

import com.infosys.procurement.audit.AuditLog;
import com.infosys.procurement.audit.AuditLogRepository;
import com.infosys.procurement.audit.AuditLogService;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MasterDataServicesTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private ProcurementSettingRepository settingRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Test
    void testCreateDepartmentEnforcesUniqueCode() {
        DepartmentService service = new DepartmentService(departmentRepository);
        when(departmentRepository.existsByCodeIgnoreCase("IT")).thenReturn(true);

        DepartmentRequest req = new DepartmentRequest(
            "it", "Information Technology", "CC-101", "David Kim",
            "david@procura.com", new BigDecimal("250000"), 2, true
        );

        assertThrows(ResponseStatusException.class, () -> service.create(req));
    }

    @Test
    void testCreateDepartmentSuccess() {
        DepartmentService service = new DepartmentService(departmentRepository);
        when(departmentRepository.existsByCodeIgnoreCase("ENG")).thenReturn(false);
        when(departmentRepository.existsByNameIgnoreCase("Engineering")).thenReturn(false);
        when(departmentRepository.save(any(Department.class))).thenAnswer(i -> i.getArgument(0));

        DepartmentRequest req = new DepartmentRequest(
            "eng", "Engineering", "CC-200", "Alex Mercer",
            "alex@procura.com", new BigDecimal("400000"), 2, true
        );

        Department created = service.create(req);
        assertEquals("ENG", created.getCode());
        assertEquals(2, created.getApprovalLevels());
        assertTrue(created.isActive());
    }

    @Test
    void testUpdateSettingsRejectsInvalidThresholdOrder() {
        ProcurementSettingService service = new ProcurementSettingService(settingRepository);
        ProcurementSettingRequest bad = new ProcurementSettingRequest(
            "Acme Corp", "USD", new BigDecimal("8.00"), new BigDecimal("25.00"),
            new BigDecimal("30000.00"), new BigDecimal("10000.00"), 5, true, true
        );

        assertThrows(ResponseStatusException.class, () -> service.updateSettings(bad));
    }

    @Test
    void testUpdateSettingsSuccess() {
        ProcurementSettingService service = new ProcurementSettingService(settingRepository);
        ProcurementSetting existing = new ProcurementSetting();
        existing.setId(1L);
        when(settingRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(settingRepository.save(any(ProcurementSetting.class))).thenAnswer(i -> i.getArgument(0));

        ProcurementSettingRequest req = new ProcurementSettingRequest(
            "ProcureFlow Corp", "USD", new BigDecimal("7.50"), new BigDecimal("15.00"),
            new BigDecimal("5000.00"), new BigDecimal("25000.00"), 3, true, true
        );

        ProcurementSetting updated = service.updateSettings(req);
        assertEquals("ProcureFlow Corp", updated.getOrganizationName());
        assertEquals(3, updated.getEscalationSlaDays());
    }

    @Test
    void testAuditLogServiceRecordsEntry() {
        AuditLogService service = new AuditLogService(auditLogRepository);
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(i -> i.getArgument(0));

        AuditLog log = service.record("SETTINGS", "UPDATED", "ProcurementSetting", "1", "Updated thresholds");
        assertEquals("SETTINGS", log.getModule());
        assertEquals("UPDATED", log.getAction());
        assertEquals("1", log.getEntityId());
    }
}
