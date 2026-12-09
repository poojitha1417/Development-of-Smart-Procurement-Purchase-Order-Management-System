package com.infosys.procurement.report;

import com.infosys.procurement.auth.SecurityUtils;
import com.infosys.procurement.auth.User;
import com.infosys.procurement.order.OrderStatus;
import com.infosys.procurement.order.PurchaseOrder;
import com.infosys.procurement.report.dto.*;
import com.infosys.procurement.requisition.Requisition;
import com.infosys.procurement.requisition.RequisitionPriority;
import com.infosys.procurement.requisition.RequisitionStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    private String getActorName() {
        return SecurityUtils.getAuthenticatedUser()
            .map(User::getName)
            .orElse("Authorized User");
    }

    @GetMapping("/dashboard")
    public DashboardMetricsResponse getDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) String department
    ) {
        ReportFilterRequest filter = new ReportFilterRequest(startDate, endDate, supplierId, department, null, null, null);
        return reportService.getDashboardMetrics(filter);
    }

    @GetMapping("/spending-trends")
    public List<MonthlySpendItem> getSpendingTrends(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long supplierId
    ) {
        return reportService.getSpendingTrends(startDate, endDate, supplierId);
    }

    @GetMapping("/supplier-performance")
    public List<TopSupplierItem> getSupplierPerformance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return reportService.getTopSuppliers(startDate, endDate);
    }

    @GetMapping("/departments")
    public List<String> getDepartments() {
        return reportService.getDepartments();
    }

    @GetMapping("/purchase-orders")
    public ReportPageResponse<PurchaseOrder> getPurchaseOrdersReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        ReportFilterRequest filter = new ReportFilterRequest(startDate, endDate, supplierId, null, null, null, status);
        return reportService.getPurchaseOrdersReport(filter, page, size);
    }

    @GetMapping("/requisitions")
    public ReportPageResponse<Requisition> getRequisitionsReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) RequisitionStatus status,
            @RequestParam(required = false) RequisitionPriority priority,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        ReportFilterRequest filter = new ReportFilterRequest(startDate, endDate, null, department, status, priority, null);
        return reportService.getRequisitionsReport(filter, page, size);
    }

    @GetMapping("/export/excel/purchase-orders")
    public ResponseEntity<byte[]> exportPurchaseOrdersExcel(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) OrderStatus status
    ) {
        ReportFilterRequest filter = new ReportFilterRequest(startDate, endDate, supplierId, null, null, null, status);
        byte[] excelBytes = reportService.exportPurchaseOrdersExcel(filter, getActorName());

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"purchase-orders-report.xlsx\"")
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(excelBytes);
    }

    @GetMapping("/export/excel/requisitions")
    public ResponseEntity<byte[]> exportRequisitionsExcel(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) RequisitionStatus status,
            @RequestParam(required = false) RequisitionPriority priority
    ) {
        ReportFilterRequest filter = new ReportFilterRequest(startDate, endDate, null, department, status, priority, null);
        byte[] excelBytes = reportService.exportRequisitionsExcel(filter, getActorName());

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"requisitions-report.xlsx\"")
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(excelBytes);
    }

    @GetMapping("/export/pdf/purchase-order/{id}")
    public ResponseEntity<byte[]> exportPurchaseOrderPdf(@PathVariable Long id) {
        byte[] pdfBytes = reportService.exportPurchaseOrderPdf(id, getActorName());
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"PurchaseOrder-" + id + ".pdf\"")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdfBytes);
    }

    @GetMapping("/export/pdf/requisition/{id}")
    public ResponseEntity<byte[]> exportRequisitionPdf(@PathVariable Long id) {
        byte[] pdfBytes = reportService.exportRequisitionPdf(id, getActorName());
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Requisition-" + id + ".pdf\"")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdfBytes);
    }
}
