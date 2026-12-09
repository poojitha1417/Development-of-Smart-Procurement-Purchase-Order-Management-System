package com.infosys.procurement.order;

import com.infosys.procurement.requisition.Requisition;
import com.infosys.procurement.requisition.RequisitionItem;
import com.infosys.procurement.requisition.RequisitionPriority;
import com.infosys.procurement.requisition.RequisitionRepository;
import com.infosys.procurement.requisition.RequisitionStatus;
import com.infosys.procurement.supplier.Supplier;
import com.infosys.procurement.supplier.SupplierRepository;
import com.infosys.procurement.supplier.SupplierStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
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
class PurchaseOrderServiceTest {

    @Mock
    private PurchaseOrderRepository orderRepository;

    @Mock
    private RequisitionRepository requisitionRepository;

    @Mock
    private SupplierRepository supplierRepository;

    @InjectMocks
    private PurchaseOrderService service;

    private Requisition approvedRequisition;
    private Supplier activeSupplier;

    @BeforeEach
    void setUp() {
        activeSupplier = new Supplier("SUP-1001", "Apex Office", "sales@apex.com", "9998887776", "Office", "Hyd", SupplierStatus.ACTIVE);

        approvedRequisition = new Requisition(
            "PR-2026-0001", "Jane Doe", "IT",
            LocalDate.now(), LocalDate.now().plusDays(10),
            RequisitionPriority.HIGH, RequisitionStatus.APPROVED,
            "Office monitors", 1L, "Apex Office"
        );
        approvedRequisition.addItem(new RequisitionItem(
            approvedRequisition, "Dell Monitor", "4K display", 2, "Units", new BigDecimal("300.00")
        ));
    }

    @Test
    void testCreateOrderFromApprovedRequisition() {
        when(requisitionRepository.findById(1L)).thenReturn(Optional.of(approvedRequisition));
        when(orderRepository.existsByRequisitionId(1L)).thenReturn(false);
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(activeSupplier));
        when(orderRepository.findMaxId()).thenReturn(0L);
        when(orderRepository.existsByPurchaseOrderNumber(any())).thenReturn(false);
        when(orderRepository.save(any(PurchaseOrder.class))).thenAnswer(i -> i.getArgument(0));

        CreateOrderFromRequisitionRequest request = new CreateOrderFromRequisitionRequest(
            1L, LocalDate.now(), LocalDate.now().plusDays(10),
            "Net 30", "Tech Park Building 3",
            new BigDecimal("30.00"), new BigDecimal("20.00"),
            "Urgent delivery", OrderStatus.ISSUED, "Officer Smith"
        );

        PurchaseOrder order = service.createFromRequisition(1L, request);

        assertNotNull(order);
        assertEquals("PO-2026-0001", order.getPurchaseOrderNumber());
        assertEquals(1, order.getItems().size());
        assertEquals(new BigDecimal("600.00"), order.getSubtotal());
        assertEquals(new BigDecimal("30.00"), order.getTaxAmount());
        assertEquals(new BigDecimal("20.00"), order.getShippingAmount());
        assertEquals(new BigDecimal("650.00"), order.getGrandTotal());
        assertEquals(OrderStatus.ISSUED, order.getStatus());
        assertEquals("Net 30", order.getPaymentTerms());
    }

    @Test
    void testCannotCreateOrderFromUnapprovedRequisition() {
        approvedRequisition.setStatus(RequisitionStatus.SUBMITTED);
        when(requisitionRepository.findById(1L)).thenReturn(Optional.of(approvedRequisition));

        CreateOrderFromRequisitionRequest request = new CreateOrderFromRequisitionRequest(
            1L, LocalDate.now(), LocalDate.now().plusDays(10),
            "Net 30", "Tech Park", BigDecimal.ZERO, BigDecimal.ZERO, "", OrderStatus.ISSUED, "Admin"
        );

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> service.createFromRequisition(1L, request));
        assertTrue(ex.getMessage().contains("only be generated from APPROVED requisitions"));
    }

    @Test
    void testCannotCreateDuplicateOrderForSameRequisition() {
        when(requisitionRepository.findById(1L)).thenReturn(Optional.of(approvedRequisition));
        when(orderRepository.existsByRequisitionId(1L)).thenReturn(true);

        CreateOrderFromRequisitionRequest request = new CreateOrderFromRequisitionRequest(
            1L, LocalDate.now(), LocalDate.now().plusDays(10),
            "Net 30", "Tech Park", BigDecimal.ZERO, BigDecimal.ZERO, "", OrderStatus.ISSUED, "Admin"
        );

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> service.createFromRequisition(1L, request));
        assertTrue(ex.getMessage().contains("already exists for Requisition"));
    }

    @Test
    void testCannotIssueToInactiveSupplier() {
        Supplier inactiveSupplier = new Supplier("SUP-1002", "Old Supplier", "old@test.com", "", "Office", "", SupplierStatus.INACTIVE);
        when(requisitionRepository.findById(1L)).thenReturn(Optional.of(approvedRequisition));
        when(orderRepository.existsByRequisitionId(1L)).thenReturn(false);
        when(supplierRepository.findById(2L)).thenReturn(Optional.of(inactiveSupplier));

        CreateOrderFromRequisitionRequest request = new CreateOrderFromRequisitionRequest(
            2L, LocalDate.now(), LocalDate.now().plusDays(10),
            "Net 30", "Tech Park", BigDecimal.ZERO, BigDecimal.ZERO, "", OrderStatus.ISSUED, "Admin"
        );

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> service.createFromRequisition(1L, request));
        assertTrue(ex.getMessage().contains("Cannot issue a purchase order to an INACTIVE supplier"));
    }

    @Test
    void testValidStatusTransitions() {
        PurchaseOrder po = new PurchaseOrder("PO-2026-0001", 1L, 1L, "Apex", LocalDate.now(), LocalDate.now().plusDays(10), OrderStatus.ISSUED, "Net 30", "Address", "");
        when(orderRepository.findById(1L)).thenReturn(Optional.of(po));
        when(orderRepository.save(any(PurchaseOrder.class))).thenAnswer(i -> i.getArgument(0));

        // ISSUED -> ACKNOWLEDGED
        PurchaseOrder updated = service.changeStatus(1L, new OrderStatusChangeRequest(OrderStatus.ACKNOWLEDGED, "Vendor", "Order received and confirmed"));
        assertEquals(OrderStatus.ACKNOWLEDGED, updated.getStatus());

        // ACKNOWLEDGED -> RECEIVED
        PurchaseOrder received = service.changeStatus(1L, new OrderStatusChangeRequest(OrderStatus.RECEIVED, "Warehouse", "Dock delivered"));
        assertEquals(OrderStatus.RECEIVED, received.getStatus());
    }

    @Test
    void testInvalidStatusTransitionFromReceived() {
        PurchaseOrder po = new PurchaseOrder("PO-2026-0001", 1L, 1L, "Apex", LocalDate.now(), LocalDate.now().plusDays(10), OrderStatus.RECEIVED, "Net 30", "Address", "");
        when(orderRepository.findById(1L)).thenReturn(Optional.of(po));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> service.changeStatus(1L, new OrderStatusChangeRequest(OrderStatus.CANCELLED, "Admin", "Cancel")));
        assertTrue(ex.getMessage().contains("fully RECEIVED"));
    }
}
