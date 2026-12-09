package com.infosys.procurement.requisition;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RequisitionServiceTest {

    @Mock
    private RequisitionRepository repository;

    @InjectMocks
    private RequisitionService service;

    private Requisition sampleRequisition;

    @BeforeEach
    void setUp() {
        sampleRequisition = new Requisition(
            "PR-2026-0001", "Jane Doe", "Engineering",
            LocalDate.now(), LocalDate.now().plusDays(10),
            RequisitionPriority.HIGH, RequisitionStatus.DRAFT,
            "Engineering monitors and accessories", 1L, "Apex Office Solutions"
        );
        sampleRequisition.addItem(new RequisitionItem(
            sampleRequisition, "Dell Monitor", "27 inch 4K", 2, "Units", new BigDecimal("300.00")
        ));
    }

    @Test
    void testCreateRequisitionCalculatesTotalsCorrectly() {
        when(repository.findMaxId()).thenReturn(0L);
        when(repository.existsByRequisitionNumber(any())).thenReturn(false);
        when(repository.save(any(Requisition.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RequisitionItemRequest item1 = new RequisitionItemRequest(
            null, "Ergonomic Chair", "High back", 3, "Units", new BigDecimal("150.00")
        );
        RequisitionItemRequest item2 = new RequisitionItemRequest(
            null, "Desk Mat", "Large", 5, "Units", new BigDecimal("20.00")
        );

        RequisitionRequest request = new RequisitionRequest(
            "Alex Mercer", "Product", LocalDate.now(), LocalDate.now().plusDays(14),
            RequisitionPriority.MEDIUM, RequisitionStatus.DRAFT,
            "Office ergonomic refresh", 1L, "Apex Office Solutions",
            List.of(item1, item2)
        );

        Requisition created = service.create(request);

        assertNotNull(created);
        assertEquals("PR-2026-0001", created.getRequisitionNumber());
        assertEquals(2, created.getItems().size());
        // 3 * 150 = 450, 5 * 20 = 100 => Total = 550.00
        assertEquals(new BigDecimal("550.00"), created.getTotalAmount());
        assertEquals(RequisitionStatus.DRAFT, created.getStatus());
    }

    @Test
    void testCannotEditApprovedRequisition() {
        sampleRequisition.setStatus(RequisitionStatus.APPROVED);
        when(repository.findById(1L)).thenReturn(Optional.of(sampleRequisition));

        RequisitionRequest updateReq = new RequisitionRequest(
            "Jane Doe", "Engineering", LocalDate.now(), LocalDate.now().plusDays(10),
            RequisitionPriority.HIGH, RequisitionStatus.APPROVED,
            "Attempted change", 1L, "Apex Office Solutions",
            List.of(new RequisitionItemRequest(null, "Cable", "", 1, "Units", new BigDecimal("10.00")))
        );

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.update(1L, updateReq));
        assertTrue(ex.getMessage().contains("Cannot modify an already approved requisition"));
    }

    @Test
    void testCannotDeleteNonDraftRequisition() {
        sampleRequisition.setStatus(RequisitionStatus.SUBMITTED);
        when(repository.findById(1L)).thenReturn(Optional.of(sampleRequisition));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.delete(1L));
        assertTrue(ex.getMessage().contains("Only requisitions in DRAFT status can be deleted"));
    }

    @Test
    void testSubmitTransitionsDraftToSubmitted() {
        when(repository.findById(1L)).thenReturn(Optional.of(sampleRequisition));
        when(repository.save(any(Requisition.class))).thenAnswer(i -> i.getArgument(0));

        Requisition submitted = service.submit(1L, new DecisionRequest("Jane Doe", "Ready for review"));

        assertEquals(RequisitionStatus.SUBMITTED, submitted.getStatus());
        assertEquals(1, submitted.getApprovalHistory().size());
        assertEquals("SUBMITTED", submitted.getApprovalHistory().get(0).getAction());
    }

    @Test
    void testApproveTransitionsSubmittedToApproved() {
        sampleRequisition.setStatus(RequisitionStatus.SUBMITTED);
        when(repository.findById(1L)).thenReturn(Optional.of(sampleRequisition));
        when(repository.save(any(Requisition.class))).thenAnswer(i -> i.getArgument(0));

        Requisition approved = service.approve(1L, new DecisionRequest("Manager Smith", "Budget cleared"));

        assertEquals(RequisitionStatus.APPROVED, approved.getStatus());
        assertEquals(1, approved.getApprovalHistory().size());
        assertEquals("APPROVED", approved.getApprovalHistory().get(0).getAction());
    }

    @Test
    void testMultiLevelApprovalRoutesToPendingBeforeFinalApproval() {
        sampleRequisition.setStatus(RequisitionStatus.SUBMITTED);
        sampleRequisition.setRequiredApprovalLevels(2);
        sampleRequisition.setCurrentApprovalLevel(0);
        when(repository.findById(1L)).thenReturn(Optional.of(sampleRequisition));
        when(repository.save(any(Requisition.class))).thenAnswer(i -> i.getArgument(0));

        Requisition level1 = service.approve(1L, new DecisionRequest("Dept Head", "L1 ok"));
        assertEquals(RequisitionStatus.PENDING_APPROVAL, level1.getStatus());
        assertEquals(1, level1.getCurrentApprovalLevel());
        assertEquals("LEVEL_1_APPROVED", level1.getApprovalHistory().get(0).getAction());

        Requisition level2 = service.approve(1L, new DecisionRequest("VP Finance", "L2 ok"));
        assertEquals(RequisitionStatus.APPROVED, level2.getStatus());
        assertEquals(2, level2.getCurrentApprovalLevel());
        assertEquals("APPROVED", level2.getApprovalHistory().get(1).getAction());
    }

    @Test
    void testEscalateMarksRequisitionEscalated() {
        sampleRequisition.setStatus(RequisitionStatus.PENDING_APPROVAL);
        when(repository.findById(1L)).thenReturn(Optional.of(sampleRequisition));
        when(repository.save(any(Requisition.class))).thenAnswer(i -> i.getArgument(0));

        Requisition escalated = service.escalate(1L, new DecisionRequest("Sarah Jenkins", "Urgent server outage"));
        assertTrue(escalated.isEscalated());
        assertEquals("Urgent server outage", escalated.getEscalationReason());
        assertEquals("ESCALATED", escalated.getApprovalHistory().get(0).getAction());
    }
}
