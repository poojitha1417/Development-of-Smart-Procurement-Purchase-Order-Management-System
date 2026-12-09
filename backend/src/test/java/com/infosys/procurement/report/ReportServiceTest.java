package com.infosys.procurement.report;

import com.infosys.procurement.order.OrderStatus;
import com.infosys.procurement.order.PurchaseOrder;
import com.infosys.procurement.order.PurchaseOrderRepository;
import com.infosys.procurement.report.dto.DashboardMetricsResponse;
import com.infosys.procurement.report.dto.ReportFilterRequest;
import com.infosys.procurement.report.export.ExcelExportService;
import com.infosys.procurement.report.export.PdfExportService;
import com.infosys.procurement.requisition.Requisition;
import com.infosys.procurement.requisition.RequisitionPriority;
import com.infosys.procurement.requisition.RequisitionRepository;
import com.infosys.procurement.requisition.RequisitionStatus;
import com.infosys.procurement.supplier.SupplierRepository;
import com.infosys.procurement.supplier.SupplierStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private PurchaseOrderRepository orderRepository;

    @Mock
    private RequisitionRepository requisitionRepository;

    @Mock
    private SupplierRepository supplierRepository;

    @Spy
    private ExcelExportService excelExportService = new ExcelExportService();

    @Spy
    private PdfExportService pdfExportService = new PdfExportService();

    @InjectMocks
    private ReportService reportService;

    private PurchaseOrder testOrder;
    private Requisition testRequisition;

    @BeforeEach
    void setUp() {
        testOrder = new PurchaseOrder(
            "PO-2026-0001", 1L, 1L, "Acme Industrial Supplies",
            LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 20),
            OrderStatus.ISSUED, "Net 30", "100 Tech Park, San Jose, CA", "Standard Delivery"
        );
        testOrder.addItem(new com.infosys.procurement.order.PurchaseOrderItem(
            testOrder, 1L, "Hydraulic Valves", "High pressure valves", 5, "Units", new BigDecimal("120.00")
        ));

        testRequisition = new Requisition(
            "REQ-2026-0001", "Sarah Buyer", "Engineering",
            LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 15),
            RequisitionPriority.HIGH, RequisitionStatus.APPROVED, "Plant maintenance replacement parts",
            1L, "Acme Industrial Supplies"
        );
        testRequisition.addItem(new com.infosys.procurement.requisition.RequisitionItem(
            testRequisition, "Hydraulic Valves", "High pressure valves", 5, "Units", new BigDecimal("120.00")
        ));
    }

    @Test
    void testDateRangeValidation_Invalid_ThrowsBadRequest() {
        LocalDate start = LocalDate.of(2026, 6, 1);
        LocalDate end = LocalDate.of(2026, 5, 1);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> reportService.validateDateRange(start, end));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("cannot be after end date"));
    }

    @Test
    void testDateRangeValidation_Valid_Succeeds() {
        LocalDate start = LocalDate.of(2026, 5, 1);
        LocalDate end = LocalDate.of(2026, 6, 1);

        assertDoesNotThrow(() -> reportService.validateDateRange(start, end));
        assertDoesNotThrow(() -> reportService.validateDateRange(start, start));
        assertDoesNotThrow(() -> reportService.validateDateRange(null, end));
    }

    @Test
    void testDashboardMetricsAggregation() {
        when(supplierRepository.count()).thenReturn(10L);
        when(supplierRepository.countByStatus(SupplierStatus.ACTIVE)).thenReturn(8L);
        when(supplierRepository.countByStatus(SupplierStatus.INACTIVE)).thenReturn(2L);

        when(requisitionRepository.count()).thenReturn(25L);
        when(requisitionRepository.countByStatus(RequisitionStatus.SUBMITTED)).thenReturn(5L);
        when(requisitionRepository.countByStatus(RequisitionStatus.APPROVED)).thenReturn(15L);
        when(requisitionRepository.countByStatus(RequisitionStatus.REJECTED)).thenReturn(2L);
        when(requisitionRepository.countByStatus(RequisitionStatus.DRAFT)).thenReturn(3L);
        when(requisitionRepository.sumTotalAmount()).thenReturn(new BigDecimal("125000.00"));

        when(orderRepository.count()).thenReturn(18L);
        when(orderRepository.countByStatus(OrderStatus.DRAFT)).thenReturn(1L);
        when(orderRepository.countByStatus(OrderStatus.ISSUED)).thenReturn(10L);
        when(orderRepository.countByStatus(OrderStatus.ACKNOWLEDGED)).thenReturn(3L);
        when(orderRepository.countByStatus(OrderStatus.RECEIVED)).thenReturn(3L);
        when(orderRepository.countByStatus(OrderStatus.CANCELLED)).thenReturn(1L);
        when(orderRepository.sumTotalCommittedSpend()).thenReturn(new BigDecimal("98000.00"));
        when(orderRepository.sumReceivedSpend()).thenReturn(new BigDecimal("24000.00"));

        List<Object[]> monthlyRows = List.of(
            new Object[]{2026, 4, new BigDecimal("45000.00"), 6L},
            new Object[]{2026, 5, new BigDecimal("53000.00"), 8L}
        );
        when(orderRepository.aggregateMonthlySpending(any(), any(), any())).thenReturn(monthlyRows);

        List<Object[]> statusRows = List.of(
            new Object[]{OrderStatus.ISSUED, 10L, new BigDecimal("60000.00")},
            new Object[]{OrderStatus.RECEIVED, 3L, new BigDecimal("24000.00")},
            new Object[]{OrderStatus.ACKNOWLEDGED, 3L, new BigDecimal("14000.00")}
        );
        when(orderRepository.aggregateStatusDistribution(any(), any(), any())).thenReturn(statusRows);

        List<Object[]> deptRows = List.of(
            new Object[]{"Engineering", 12L, new BigDecimal("70000.00")},
            new Object[]{"Operations", 8L, new BigDecimal("40000.00")}
        );
        when(requisitionRepository.aggregateDepartmentSpending(any(), any())).thenReturn(deptRows);

        List<Object[]> suppRows = new ArrayList<>();
        suppRows.add(new Object[]{1L, "Acme Industrial Supplies", 6L, new BigDecimal("45000.00")});
        when(orderRepository.aggregateTopSuppliers(any(), any())).thenReturn(suppRows);

        ReportFilterRequest filter = new ReportFilterRequest(null, null, null, null, null, null, null);
        DashboardMetricsResponse metrics = reportService.getDashboardMetrics(filter);

        assertNotNull(metrics);
        assertEquals(10L, metrics.totalSuppliers());
        assertEquals(8L, metrics.activeSuppliers());
        assertEquals(2L, metrics.inactiveSuppliers());
        assertEquals(25L, metrics.totalRequisitions());
        assertEquals(5L, metrics.pendingRequisitions());
        assertEquals(15L, metrics.approvedRequisitions());
        assertEquals(18L, metrics.totalOrders());
        assertEquals(new BigDecimal("98000.00"), metrics.totalCommittedSpend());
        assertEquals(new BigDecimal("24000.00"), metrics.totalReceivedSpend());

        assertEquals(2, metrics.monthlySpendingTrends().size());
        assertEquals("2026-04", metrics.monthlySpendingTrends().get(0).month());
        assertEquals(new BigDecimal("45000.00"), metrics.monthlySpendingTrends().get(0).totalSpend());

        assertEquals(3, metrics.orderStatusDistribution().size());
        assertEquals("ISSUED", metrics.orderStatusDistribution().get(0).status());

        assertEquals(2, metrics.departmentSpending().size());
        assertEquals("Engineering", metrics.departmentSpending().get(0).department());

        assertEquals(1, metrics.topSuppliers().size());
        assertEquals("Acme Industrial Supplies", metrics.topSuppliers().get(0).supplierName());
    }

    @Test
    void testEmptyReportResults_HandledGracefully() {
        when(orderRepository.aggregateMonthlySpending(any(), any(), any())).thenReturn(new ArrayList<>());
        when(orderRepository.aggregateStatusDistribution(any(), any(), any())).thenReturn(new ArrayList<>());
        when(requisitionRepository.aggregateDepartmentSpending(any(), any())).thenReturn(new ArrayList<>());
        when(orderRepository.aggregateTopSuppliers(any(), any())).thenReturn(new ArrayList<>());

        ReportFilterRequest filter = new ReportFilterRequest(null, null, null, null, null, null, null);
        DashboardMetricsResponse metrics = reportService.getDashboardMetrics(filter);

        assertNotNull(metrics);
        assertTrue(metrics.monthlySpendingTrends().isEmpty());
        assertTrue(metrics.orderStatusDistribution().isEmpty());
        assertTrue(metrics.departmentSpending().isEmpty());
        assertTrue(metrics.topSuppliers().isEmpty());
    }

    @Test
    void testExcelExport_PurchaseOrders_GeneratesValidWorkbook() {
        when(orderRepository.findReportOrders(any(), any(), any(), any())).thenReturn(List.of(testOrder));

        ReportFilterRequest filter = new ReportFilterRequest(null, null, null, null, null, null, null);
        byte[] excelBytes = reportService.exportPurchaseOrdersExcel(filter, "Test Admin");

        assertNotNull(excelBytes);
        assertTrue(excelBytes.length > 500);
        // XLSX is a ZIP file starting with magic bytes PK (0x50, 0x4B)
        assertEquals((byte) 'P', excelBytes[0]);
        assertEquals((byte) 'K', excelBytes[1]);
    }

    @Test
    void testExcelExport_FormulaInjectionPrevention() {
        assertEquals("'=1+1", excelExportService.sanitizeForExcel("=1+1"));
        assertEquals("'+cmd", excelExportService.sanitizeForExcel("+cmd"));
        assertEquals("'-calc", excelExportService.sanitizeForExcel("-calc"));
        assertEquals("'@SUM(A1:A10)", excelExportService.sanitizeForExcel("@SUM(A1:A10)"));
        assertEquals("Regular Text", excelExportService.sanitizeForExcel("Regular Text"));
        assertEquals("", excelExportService.sanitizeForExcel(""));
        assertEquals("", excelExportService.sanitizeForExcel(null));
    }

    @Test
    void testPdfExport_PurchaseOrder_GeneratesValidPdf() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(testOrder));

        byte[] pdfBytes = reportService.exportPurchaseOrderPdf(1L, "Test Admin");

        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 1000);
        // PDF magic header %PDF-
        assertEquals((byte) '%', pdfBytes[0]);
        assertEquals((byte) 'P', pdfBytes[1]);
        assertEquals((byte) 'D', pdfBytes[2]);
        assertEquals((byte) 'F', pdfBytes[3]);
    }

    @Test
    void testPdfExport_Requisition_GeneratesValidPdf() {
        when(requisitionRepository.findById(1L)).thenReturn(Optional.of(testRequisition));

        byte[] pdfBytes = reportService.exportRequisitionPdf(1L, "Test Admin");

        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 1000);
        // PDF magic header %PDF-
        assertEquals((byte) '%', pdfBytes[0]);
        assertEquals((byte) 'P', pdfBytes[1]);
        assertEquals((byte) 'D', pdfBytes[2]);
        assertEquals((byte) 'F', pdfBytes[3]);
    }

    @Test
    void testPurchaseOrderNotFound_PdfExport_ThrowsNotFound() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> reportService.exportPurchaseOrderPdf(999L, "Test Admin"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
