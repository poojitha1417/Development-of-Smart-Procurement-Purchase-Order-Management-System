package com.infosys.procurement.report;

import com.infosys.procurement.order.OrderStatus;
import com.infosys.procurement.order.PurchaseOrder;
import com.infosys.procurement.order.PurchaseOrderRepository;
import com.infosys.procurement.report.dto.*;
import com.infosys.procurement.report.export.ExcelExportService;
import com.infosys.procurement.report.export.PdfExportService;
import com.infosys.procurement.requisition.Requisition;
import com.infosys.procurement.requisition.RequisitionRepository;
import com.infosys.procurement.requisition.RequisitionStatus;
import com.infosys.procurement.supplier.Supplier;
import com.infosys.procurement.supplier.SupplierRepository;
import com.infosys.procurement.supplier.SupplierStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final PurchaseOrderRepository orderRepository;
    private final RequisitionRepository requisitionRepository;
    private final SupplierRepository supplierRepository;
    private final ExcelExportService excelExportService;
    private final PdfExportService pdfExportService;

    public ReportService(
            PurchaseOrderRepository orderRepository,
            RequisitionRepository requisitionRepository,
            SupplierRepository supplierRepository,
            ExcelExportService excelExportService,
            PdfExportService pdfExportService
    ) {
        this.orderRepository = orderRepository;
        this.requisitionRepository = requisitionRepository;
        this.supplierRepository = supplierRepository;
        this.excelExportService = excelExportService;
        this.pdfExportService = pdfExportService;
    }

    public void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid date range: Start date (" + startDate + ") cannot be after end date (" + endDate + ")."
            );
        }
    }

    public DashboardMetricsResponse getDashboardMetrics(ReportFilterRequest filters) {
        validateDateRange(filters.startDate(), filters.endDate());

        // Supplier KPIs
        long totalSuppliers = supplierRepository.count();
        long activeSuppliers = supplierRepository.countByStatus(SupplierStatus.ACTIVE);
        long inactiveSuppliers = supplierRepository.countByStatus(SupplierStatus.INACTIVE);

        // Requisition KPIs
        long totalRequisitions = requisitionRepository.count();
        long pendingRequisitions = requisitionRepository.countByStatus(RequisitionStatus.SUBMITTED);
        long approvedRequisitions = requisitionRepository.countByStatus(RequisitionStatus.APPROVED);
        long rejectedRequisitions = requisitionRepository.countByStatus(RequisitionStatus.REJECTED);
        long draftRequisitions = requisitionRepository.countByStatus(RequisitionStatus.DRAFT);
        BigDecimal totalRequisitionValue = requisitionRepository.sumTotalAmount();

        // Purchase Order KPIs
        long totalOrders = orderRepository.count();
        long draftOrders = orderRepository.countByStatus(OrderStatus.DRAFT);
        long issuedOrders = orderRepository.countByStatus(OrderStatus.ISSUED);
        long acknowledgedOrders = orderRepository.countByStatus(OrderStatus.ACKNOWLEDGED);
        long receivedOrders = orderRepository.countByStatus(OrderStatus.RECEIVED);
        long cancelledOrders = orderRepository.countByStatus(OrderStatus.CANCELLED);

        // Spend Totals
        BigDecimal totalCommittedSpend = orderRepository.sumTotalCommittedSpend();
        BigDecimal totalReceivedSpend = orderRepository.sumReceivedSpend();

        // Monthly Spending Trends
        List<MonthlySpendItem> monthlyTrends = getSpendingTrends(
            filters.startDate(), filters.endDate(), filters.supplierId()
        );

        // Status Distribution
        List<StatusDistributionItem> statusDistribution = getOrderStatusDistribution(
            filters.startDate(), filters.endDate(), filters.supplierId()
        );

        // Department Spending
        List<DepartmentSpendItem> departmentSpending = getDepartmentSpending(
            filters.startDate(), filters.endDate()
        );

        // Top Suppliers
        List<TopSupplierItem> topSuppliers = getTopSuppliers(
            filters.startDate(), filters.endDate()
        );

        return new DashboardMetricsResponse(
            totalSuppliers, activeSuppliers, inactiveSuppliers,
            totalRequisitions, pendingRequisitions, approvedRequisitions, rejectedRequisitions, draftRequisitions,
            totalOrders, draftOrders, issuedOrders, acknowledgedOrders, receivedOrders, cancelledOrders,
            totalCommittedSpend, totalReceivedSpend, totalRequisitionValue,
            monthlyTrends, statusDistribution, departmentSpending, topSuppliers
        );
    }

    public List<MonthlySpendItem> getSpendingTrends(LocalDate startDate, LocalDate endDate, Long supplierId) {
        validateDateRange(startDate, endDate);
        List<Object[]> rows = orderRepository.aggregateMonthlySpending(startDate, endDate, supplierId);
        List<MonthlySpendItem> items = new ArrayList<>();
        for (Object[] row : rows) {
            int year = ((Number) row[0]).intValue();
            int month = ((Number) row[1]).intValue();
            BigDecimal spend = (BigDecimal) row[2];
            long count = ((Number) row[3]).longValue();
            String monthKey = String.format("%04d-%02d", year, month);
            items.add(new MonthlySpendItem(monthKey, spend, count));
        }
        return items;
    }

    public List<StatusDistributionItem> getOrderStatusDistribution(LocalDate startDate, LocalDate endDate, Long supplierId) {
        validateDateRange(startDate, endDate);
        List<Object[]> rows = orderRepository.aggregateStatusDistribution(startDate, endDate, supplierId);
        List<StatusDistributionItem> items = new ArrayList<>();

        BigDecimal totalSum = BigDecimal.ZERO;
        for (Object[] row : rows) {
            BigDecimal amt = (BigDecimal) row[2];
            if (amt != null) totalSum = totalSum.add(amt);
        }

        for (Object[] row : rows) {
            OrderStatus status = (OrderStatus) row[0];
            long count = ((Number) row[1]).longValue();
            BigDecimal amount = row[2] != null ? (BigDecimal) row[2] : BigDecimal.ZERO;
            double pct = totalSum.compareTo(BigDecimal.ZERO) > 0
                ? amount.divide(totalSum, 4, RoundingMode.HALF_UP).doubleValue() * 100.0
                : 0.0;
            items.add(new StatusDistributionItem(status.name(), count, amount, Math.round(pct * 10.0) / 10.0));
        }
        return items;
    }

    public List<DepartmentSpendItem> getDepartmentSpending(LocalDate startDate, LocalDate endDate) {
        validateDateRange(startDate, endDate);
        List<Object[]> rows = requisitionRepository.aggregateDepartmentSpending(startDate, endDate);
        List<DepartmentSpendItem> items = new ArrayList<>();

        BigDecimal totalSum = BigDecimal.ZERO;
        for (Object[] row : rows) {
            BigDecimal amt = (BigDecimal) row[2];
            if (amt != null) totalSum = totalSum.add(amt);
        }

        for (Object[] row : rows) {
            String dept = (String) row[0];
            long count = ((Number) row[1]).longValue();
            BigDecimal amount = row[2] != null ? (BigDecimal) row[2] : BigDecimal.ZERO;
            double pct = totalSum.compareTo(BigDecimal.ZERO) > 0
                ? amount.divide(totalSum, 4, RoundingMode.HALF_UP).doubleValue() * 100.0
                : 0.0;
            items.add(new DepartmentSpendItem(dept, count, amount, Math.round(pct * 10.0) / 10.0));
        }
        return items;
    }

    public List<TopSupplierItem> getTopSuppliers(LocalDate startDate, LocalDate endDate) {
        validateDateRange(startDate, endDate);
        List<Object[]> rows = orderRepository.aggregateTopSuppliers(startDate, endDate);
        List<TopSupplierItem> items = new ArrayList<>();

        for (Object[] row : rows) {
            Long suppId = (Long) row[0];
            String name = (String) row[1];
            long orderCount = ((Number) row[2]).longValue();
            BigDecimal totalSpend = row[3] != null ? (BigDecimal) row[3] : BigDecimal.ZERO;

            String code = "SUP-" + suppId;
            boolean active = true;
            Optional<Supplier> sOpt = supplierRepository.findById(suppId);
            if (sOpt.isPresent()) {
                code = sOpt.get().getSupplierCode();
                active = sOpt.get().getStatus() == SupplierStatus.ACTIVE;
            }

            items.add(new TopSupplierItem(suppId, code, name, orderCount, totalSpend, active));
        }
        return items;
    }

    public ReportPageResponse<PurchaseOrder> getPurchaseOrdersReport(
            ReportFilterRequest filters, int page, int size
    ) {
        validateDateRange(filters.startDate(), filters.endDate());
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "orderDate", "id"));
        Page<PurchaseOrder> orderPage = orderRepository.findReportOrdersPage(
            filters.startDate(), filters.endDate(), filters.supplierId(), filters.orderStatus(), pageable
        );
        return new ReportPageResponse<>(
            orderPage.getContent(), orderPage.getNumber(), orderPage.getSize(),
            orderPage.getTotalElements(), orderPage.getTotalPages()
        );
    }

    public ReportPageResponse<Requisition> getRequisitionsReport(
            ReportFilterRequest filters, int page, int size
    ) {
        validateDateRange(filters.startDate(), filters.endDate());
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "requisitionDate", "id"));
        Page<Requisition> reqPage = requisitionRepository.findReportRequisitionsPage(
            filters.startDate(), filters.endDate(), filters.department(),
            filters.requisitionStatus(), filters.requisitionPriority(), pageable
        );
        return new ReportPageResponse<>(
            reqPage.getContent(), reqPage.getNumber(), reqPage.getSize(),
            reqPage.getTotalElements(), reqPage.getTotalPages()
        );
    }

    public List<String> getDepartments() {
        return requisitionRepository.findDistinctDepartments();
    }

    public byte[] exportPurchaseOrdersExcel(ReportFilterRequest filters, String actor) {
        validateDateRange(filters.startDate(), filters.endDate());
        List<PurchaseOrder> orders = orderRepository.findReportOrders(
            filters.startDate(), filters.endDate(), filters.supplierId(), filters.orderStatus()
        );

        Map<String, String> filterMap = new LinkedHashMap<>();
        if (filters.startDate() != null) filterMap.put("Start Date", filters.startDate().toString());
        if (filters.endDate() != null) filterMap.put("End Date", filters.endDate().toString());
        if (filters.orderStatus() != null) filterMap.put("Order Status", filters.orderStatus().name());
        if (filters.supplierId() != null) {
            String suppLabel = "SUP-" + filters.supplierId();
            supplierRepository.findById(filters.supplierId()).ifPresent(s -> filterMap.put("Supplier", s.getName()));
            if (!filterMap.containsKey("Supplier")) filterMap.put("Supplier ID", suppLabel);
        }

        return excelExportService.exportPurchaseOrders(orders, filterMap, actor);
    }

    public byte[] exportRequisitionsExcel(ReportFilterRequest filters, String actor) {
        validateDateRange(filters.startDate(), filters.endDate());
        List<Requisition> requisitions = requisitionRepository.findReportRequisitions(
            filters.startDate(), filters.endDate(), filters.department(),
            filters.requisitionStatus(), filters.requisitionPriority()
        );

        Map<String, String> filterMap = new LinkedHashMap<>();
        if (filters.startDate() != null) filterMap.put("Start Date", filters.startDate().toString());
        if (filters.endDate() != null) filterMap.put("End Date", filters.endDate().toString());
        if (filters.department() != null && !filters.department().isBlank()) filterMap.put("Department", filters.department());
        if (filters.requisitionStatus() != null) filterMap.put("Requisition Status", filters.requisitionStatus().name());
        if (filters.requisitionPriority() != null) filterMap.put("Priority", filters.requisitionPriority().name());

        return excelExportService.exportRequisitions(requisitions, filterMap, actor);
    }

    public byte[] exportPurchaseOrderPdf(Long poId, String actor) {
        PurchaseOrder po = orderRepository.findById(poId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase Order not found with ID: " + poId));
        return pdfExportService.exportPurchaseOrderPdf(po, actor);
    }

    public byte[] exportRequisitionPdf(Long reqId, String actor) {
        Requisition req = requisitionRepository.findById(reqId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requisition not found with ID: " + reqId));
        return pdfExportService.exportRequisitionPdf(req, actor);
    }
}
