package com.infosys.procurement.report.export;

import com.infosys.procurement.order.PurchaseOrder;
import com.infosys.procurement.requisition.Requisition;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class ExcelExportService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Prevents CSV/Spreadsheet formula injection by prepending a single quote
     * to any text string starting with =, +, -, @, \t, or \r.
     */
    public String sanitizeForExcel(String input) {
        if (input == null) return "";
        String trimmed = input.trim();
        if (trimmed.isEmpty()) return "";
        char firstChar = trimmed.charAt(0);
        if (firstChar == '=' || firstChar == '+' || firstChar == '-' || firstChar == '@' || firstChar == '\t' || firstChar == '\r') {
            return "'" + trimmed;
        }
        return trimmed;
    }

    public byte[] exportPurchaseOrders(List<PurchaseOrder> orders, Map<String, String> activeFilters, String generatedBy) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CreationHelper createHelper = workbook.getCreationHelper();

            // Setup Fonts and Styles
            XSSFFont headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerFont.setFontHeightInPoints((short) 10);

            XSSFCellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(new XSSFColor(new java.awt.Color(30, 41, 59), null)); // Slate 800
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setFont(headerFont);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setBorderBottom(BorderStyle.THIN);

            XSSFCellStyle titleStyle = workbook.createCellStyle();
            XSSFFont titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            titleFont.setColor(new XSSFColor(new java.awt.Color(37, 99, 235), null)); // Blue 600
            titleStyle.setFont(titleFont);

            XSSFCellStyle currencyStyle = workbook.createCellStyle();
            currencyStyle.setDataFormat(createHelper.createDataFormat().getFormat("$#,##0.00"));
            currencyStyle.setAlignment(HorizontalAlignment.RIGHT);

            XSSFCellStyle dateStyle = workbook.createCellStyle();
            dateStyle.setDataFormat(createHelper.createDataFormat().getFormat("yyyy-mm-dd"));
            dateStyle.setAlignment(HorizontalAlignment.CENTER);

            XSSFCellStyle centerStyle = workbook.createCellStyle();
            centerStyle.setAlignment(HorizontalAlignment.CENTER);

            XSSFCellStyle totalStyle = workbook.createCellStyle();
            XSSFFont totalFont = workbook.createFont();
            totalFont.setBold(true);
            totalStyle.setFont(totalFont);
            totalStyle.setDataFormat(createHelper.createDataFormat().getFormat("$#,##0.00"));
            totalStyle.setBorderTop(BorderStyle.THIN);
            totalStyle.setBorderBottom(BorderStyle.DOUBLE);

            // ==================== SHEET 1: Summary KPIs ====================
            Sheet summarySheet = workbook.createSheet("Executive Summary");
            summarySheet.setDisplayGridlines(true);

            Row r0 = summarySheet.createRow(1);
            Cell cTitle = r0.createCell(1);
            cTitle.setCellValue("Procura - Purchase Order Executive Summary");
            cTitle.setCellStyle(titleStyle);

            Row r1 = summarySheet.createRow(2);
            r1.createCell(1).setCellValue("Generated at: " + LocalDateTime.now().format(TIMESTAMP_FORMATTER) + " | Actor: " + sanitizeForExcel(generatedBy));

            // Filters Box
            Row rFTitle = summarySheet.createRow(4);
            Cell cFTitle = rFTitle.createCell(1);
            cFTitle.setCellValue("Applied Report Filters");
            XSSFFont boldFont = workbook.createFont();
            boldFont.setBold(true);
            XSSFCellStyle boldStyle = workbook.createCellStyle();
            boldStyle.setFont(boldFont);
            cFTitle.setCellStyle(boldStyle);

            int filterRowIdx = 5;
            if (activeFilters == null || activeFilters.isEmpty()) {
                Row rf = summarySheet.createRow(filterRowIdx++);
                rf.createCell(1).setCellValue("All records included (No filters applied)");
            } else {
                for (Map.Entry<String, String> entry : activeFilters.entrySet()) {
                    Row rf = summarySheet.createRow(filterRowIdx++);
                    rf.createCell(1).setCellValue(entry.getKey() + ":");
                    rf.createCell(2).setCellValue(sanitizeForExcel(entry.getValue()));
                }
            }

            // High-Level KPIs
            long totalCount = orders.size();
            long receivedCount = orders.stream().filter(o -> "RECEIVED".equalsIgnoreCase(o.getStatus().name())).count();
            long issuedCount = orders.stream().filter(o -> "ISSUED".equalsIgnoreCase(o.getStatus().name())).count();
            long cancelledCount = orders.stream().filter(o -> "CANCELLED".equalsIgnoreCase(o.getStatus().name())).count();

            BigDecimal totalSpend = orders.stream()
                .filter(o -> !"CANCELLED".equalsIgnoreCase(o.getStatus().name()))
                .map(PurchaseOrder::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal receivedSpend = orders.stream()
                .filter(o -> "RECEIVED".equalsIgnoreCase(o.getStatus().name()))
                .map(PurchaseOrder::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            int kpiRowIdx = filterRowIdx + 2;
            Row rKpiH = summarySheet.createRow(kpiRowIdx++);
            rKpiH.createCell(1).setCellValue("Metric");
            rKpiH.createCell(2).setCellValue("Value");
            rKpiH.getCell(1).setCellStyle(boldStyle);
            rKpiH.getCell(2).setCellStyle(boldStyle);

            Row rK1 = summarySheet.createRow(kpiRowIdx++);
            rK1.createCell(1).setCellValue("Total Purchase Orders");
            rK1.createCell(2).setCellValue(totalCount);

            Row rK2 = summarySheet.createRow(kpiRowIdx++);
            rK2.createCell(1).setCellValue("Active Issued Orders");
            rK2.createCell(2).setCellValue(issuedCount);

            Row rK3 = summarySheet.createRow(kpiRowIdx++);
            rK3.createCell(1).setCellValue("Completed / Received Orders");
            rK3.createCell(2).setCellValue(receivedCount);

            Row rK4 = summarySheet.createRow(kpiRowIdx++);
            rK4.createCell(1).setCellValue("Cancelled Orders");
            rK4.createCell(2).setCellValue(cancelledCount);

            Row rK5 = summarySheet.createRow(kpiRowIdx++);
            rK5.createCell(1).setCellValue("Total Committed Spend (Excl. Cancelled)");
            Cell cS1 = rK5.createCell(2);
            cS1.setCellValue(totalSpend.doubleValue());
            cS1.setCellStyle(currencyStyle);

            Row rK6 = summarySheet.createRow(kpiRowIdx++);
            rK6.createCell(1).setCellValue("Total Fulfilled / Received Spend");
            Cell cS2 = rK6.createCell(2);
            cS2.setCellValue(receivedSpend.doubleValue());
            cS2.setCellStyle(currencyStyle);

            summarySheet.autoSizeColumn(1);
            summarySheet.autoSizeColumn(2);

            // ==================== SHEET 2: Detailed Register ====================
            Sheet dataSheet = workbook.createSheet("Orders Register");
            dataSheet.setDisplayGridlines(true);

            String[] columns = {
                "PO Number", "Requisition Ref", "Order Date", "Delivery Date",
                "Supplier Code", "Supplier Name", "Status", "Items",
                "Subtotal", "Tax Amount", "Shipping", "Grand Total",
                "Payment Terms", "Delivery Address", "Notes"
            };

            Row headerRow = dataSheet.createRow(0);
            headerRow.setHeightInPoints(24);
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            BigDecimal subtotalSum = BigDecimal.ZERO;
            BigDecimal taxSum = BigDecimal.ZERO;
            BigDecimal shippingSum = BigDecimal.ZERO;
            BigDecimal grandTotalSum = BigDecimal.ZERO;

            for (PurchaseOrder po : orders) {
                Row row = dataSheet.createRow(rowIdx++);

                row.createCell(0).setCellValue(sanitizeForExcel(po.getPurchaseOrderNumber()));
                row.createCell(1).setCellValue(po.getRequisitionId() != null ? "REQ-" + po.getRequisitionId() : "Direct");
                row.getCell(0).setCellStyle(centerStyle);
                row.getCell(1).setCellStyle(centerStyle);

                Cell cOrderDate = row.createCell(2);
                cOrderDate.setCellValue(po.getOrderDate() != null ? po.getOrderDate().format(DATE_FORMATTER) : "");
                cOrderDate.setCellStyle(dateStyle);

                Cell cDelivDate = row.createCell(3);
                cDelivDate.setCellValue(po.getExpectedDeliveryDate() != null ? po.getExpectedDeliveryDate().format(DATE_FORMATTER) : "");
                cDelivDate.setCellStyle(dateStyle);

                row.createCell(4).setCellValue(po.getSupplierId() != null ? "SUP-" + po.getSupplierId() : "");
                row.createCell(5).setCellValue(sanitizeForExcel(po.getSupplierName()));

                Cell cStatus = row.createCell(6);
                cStatus.setCellValue(po.getStatus().name());
                cStatus.setCellStyle(centerStyle);

                Cell cItems = row.createCell(7);
                cItems.setCellValue(po.getItems() != null ? po.getItems().size() : 0);
                cItems.setCellStyle(centerStyle);

                Cell cSubtotal = row.createCell(8);
                cSubtotal.setCellValue(po.getSubtotal() != null ? po.getSubtotal().doubleValue() : 0.0);
                cSubtotal.setCellStyle(currencyStyle);

                Cell cTax = row.createCell(9);
                cTax.setCellValue(po.getTaxAmount() != null ? po.getTaxAmount().doubleValue() : 0.0);
                cTax.setCellStyle(currencyStyle);

                Cell cShip = row.createCell(10);
                cShip.setCellValue(po.getShippingAmount() != null ? po.getShippingAmount().doubleValue() : 0.0);
                cShip.setCellStyle(currencyStyle);

                Cell cGrand = row.createCell(11);
                cGrand.setCellValue(po.getGrandTotal() != null ? po.getGrandTotal().doubleValue() : 0.0);
                cGrand.setCellStyle(currencyStyle);

                row.createCell(12).setCellValue(sanitizeForExcel(po.getPaymentTerms()));
                row.createCell(13).setCellValue(sanitizeForExcel(po.getDeliveryAddress()));
                row.createCell(14).setCellValue(sanitizeForExcel(po.getNotes()));

                if (!"CANCELLED".equalsIgnoreCase(po.getStatus().name())) {
                    subtotalSum = subtotalSum.add(po.getSubtotal() != null ? po.getSubtotal() : BigDecimal.ZERO);
                    taxSum = taxSum.add(po.getTaxAmount() != null ? po.getTaxAmount() : BigDecimal.ZERO);
                    shippingSum = shippingSum.add(po.getShippingAmount() != null ? po.getShippingAmount() : BigDecimal.ZERO);
                    grandTotalSum = grandTotalSum.add(po.getGrandTotal() != null ? po.getGrandTotal() : BigDecimal.ZERO);
                }
            }

            // Summary Totals Row
            Row totalRow = dataSheet.createRow(rowIdx);
            Cell cTotLabel = totalRow.createCell(7);
            cTotLabel.setCellValue("Total (Active):");
            cTotLabel.setCellStyle(boldStyle);

            Cell cTotSub = totalRow.createCell(8);
            cTotSub.setCellValue(subtotalSum.doubleValue());
            cTotSub.setCellStyle(totalStyle);

            Cell cTotTax = totalRow.createCell(9);
            cTotTax.setCellValue(taxSum.doubleValue());
            cTotTax.setCellStyle(totalStyle);

            Cell cTotShip = totalRow.createCell(10);
            cTotShip.setCellValue(shippingSum.doubleValue());
            cTotShip.setCellStyle(totalStyle);

            Cell cTotGrand = totalRow.createCell(11);
            cTotGrand.setCellValue(grandTotalSum.doubleValue());
            cTotGrand.setCellStyle(totalStyle);

            // Auto-size columns
            for (int i = 0; i < columns.length; i++) {
                dataSheet.autoSizeColumn(i);
                int currentWidth = dataSheet.getColumnWidth(i);
                dataSheet.setColumnWidth(i, Math.max(currentWidth + 1000, 3200));
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new RuntimeException("Failed to generate purchase orders Excel export", ex);
        }
    }

    public byte[] exportRequisitions(List<Requisition> requisitions, Map<String, String> activeFilters, String generatedBy) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CreationHelper createHelper = workbook.getCreationHelper();

            XSSFFont headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerFont.setFontHeightInPoints((short) 10);

            XSSFCellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(new XSSFColor(new java.awt.Color(30, 41, 59), null));
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setFont(headerFont);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            XSSFCellStyle titleStyle = workbook.createCellStyle();
            XSSFFont titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            titleFont.setColor(new XSSFColor(new java.awt.Color(37, 99, 235), null));
            titleStyle.setFont(titleFont);

            XSSFCellStyle currencyStyle = workbook.createCellStyle();
            currencyStyle.setDataFormat(createHelper.createDataFormat().getFormat("$#,##0.00"));
            currencyStyle.setAlignment(HorizontalAlignment.RIGHT);

            XSSFCellStyle dateStyle = workbook.createCellStyle();
            dateStyle.setDataFormat(createHelper.createDataFormat().getFormat("yyyy-mm-dd"));
            dateStyle.setAlignment(HorizontalAlignment.CENTER);

            XSSFCellStyle centerStyle = workbook.createCellStyle();
            centerStyle.setAlignment(HorizontalAlignment.CENTER);

            XSSFCellStyle totalStyle = workbook.createCellStyle();
            XSSFFont totalFont = workbook.createFont();
            totalFont.setBold(true);
            totalStyle.setFont(totalFont);
            totalStyle.setDataFormat(createHelper.createDataFormat().getFormat("$#,##0.00"));
            totalStyle.setBorderTop(BorderStyle.THIN);
            totalStyle.setBorderBottom(BorderStyle.DOUBLE);

            // ==================== SHEET 1: Summary ====================
            Sheet summarySheet = workbook.createSheet("Executive Summary");
            summarySheet.setDisplayGridlines(true);

            Row r0 = summarySheet.createRow(1);
            Cell cTitle = r0.createCell(1);
            cTitle.setCellValue("Procura - Purchase Requisitions Summary");
            cTitle.setCellStyle(titleStyle);

            Row r1 = summarySheet.createRow(2);
            r1.createCell(1).setCellValue("Generated at: " + LocalDateTime.now().format(TIMESTAMP_FORMATTER) + " | Actor: " + sanitizeForExcel(generatedBy));

            int filterRowIdx = 4;
            Row rFTitle = summarySheet.createRow(filterRowIdx++);
            Cell cFTitle = rFTitle.createCell(1);
            cFTitle.setCellValue("Applied Report Filters");
            XSSFFont boldFont = workbook.createFont();
            boldFont.setBold(true);
            XSSFCellStyle boldStyle = workbook.createCellStyle();
            boldStyle.setFont(boldFont);
            cFTitle.setCellStyle(boldStyle);

            if (activeFilters == null || activeFilters.isEmpty()) {
                Row rf = summarySheet.createRow(filterRowIdx++);
                rf.createCell(1).setCellValue("All records included (No filters applied)");
            } else {
                for (Map.Entry<String, String> entry : activeFilters.entrySet()) {
                    Row rf = summarySheet.createRow(filterRowIdx++);
                    rf.createCell(1).setCellValue(entry.getKey() + ":");
                    rf.createCell(2).setCellValue(sanitizeForExcel(entry.getValue()));
                }
            }

            long totalCount = requisitions.size();
            long approvedCount = requisitions.stream().filter(r -> "APPROVED".equalsIgnoreCase(r.getStatus().name())).count();
            long pendingCount = requisitions.stream().filter(r -> "SUBMITTED".equalsIgnoreCase(r.getStatus().name())).count();
            long draftCount = requisitions.stream().filter(r -> "DRAFT".equalsIgnoreCase(r.getStatus().name())).count();
            long rejectedCount = requisitions.stream().filter(r -> "REJECTED".equalsIgnoreCase(r.getStatus().name())).count();

            BigDecimal totalValue = requisitions.stream()
                .map(Requisition::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            int kpiRowIdx = filterRowIdx + 2;
            Row rKpiH = summarySheet.createRow(kpiRowIdx++);
            rKpiH.createCell(1).setCellValue("Metric");
            rKpiH.createCell(2).setCellValue("Value");
            rKpiH.getCell(1).setCellStyle(boldStyle);
            rKpiH.getCell(2).setCellStyle(boldStyle);

            Row rK1 = summarySheet.createRow(kpiRowIdx++);
            rK1.createCell(1).setCellValue("Total Requisitions");
            rK1.createCell(2).setCellValue(totalCount);

            Row rK2 = summarySheet.createRow(kpiRowIdx++);
            rK2.createCell(1).setCellValue("Approved Requisitions");
            rK2.createCell(2).setCellValue(approvedCount);

            Row rK3 = summarySheet.createRow(kpiRowIdx++);
            rK3.createCell(1).setCellValue("Pending Approvals");
            rK3.createCell(2).setCellValue(pendingCount);

            Row rK4 = summarySheet.createRow(kpiRowIdx++);
            rK4.createCell(1).setCellValue("Draft Requisitions");
            rK4.createCell(2).setCellValue(draftCount);

            Row rK5 = summarySheet.createRow(kpiRowIdx++);
            rK5.createCell(1).setCellValue("Rejected Requisitions");
            rK5.createCell(2).setCellValue(rejectedCount);

            Row rK6 = summarySheet.createRow(kpiRowIdx++);
            rK6.createCell(1).setCellValue("Total Estimated Value");
            Cell cVal = rK6.createCell(2);
            cVal.setCellValue(totalValue.doubleValue());
            cVal.setCellStyle(currencyStyle);

            summarySheet.autoSizeColumn(1);
            summarySheet.autoSizeColumn(2);

            // ==================== SHEET 2: Requisitions Register ====================
            Sheet dataSheet = workbook.createSheet("Requisitions Register");
            dataSheet.setDisplayGridlines(true);

            String[] columns = {
                "Requisition Number", "Date", "Required By", "Requester",
                "Department", "Priority", "Status", "Preferred Supplier",
                "Total Amount", "Items Count", "Business Justification"
            };

            Row headerRow = dataSheet.createRow(0);
            headerRow.setHeightInPoints(24);
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            BigDecimal sumTotal = BigDecimal.ZERO;

            for (Requisition req : requisitions) {
                Row row = dataSheet.createRow(rowIdx++);

                row.createCell(0).setCellValue(sanitizeForExcel(req.getRequisitionNumber()));
                row.getCell(0).setCellStyle(centerStyle);

                Cell cReqDate = row.createCell(1);
                cReqDate.setCellValue(req.getRequisitionDate() != null ? req.getRequisitionDate().format(DATE_FORMATTER) : "");
                cReqDate.setCellStyle(dateStyle);

                Cell cDelDate = row.createCell(2);
                cDelDate.setCellValue(req.getRequiredDeliveryDate() != null ? req.getRequiredDeliveryDate().format(DATE_FORMATTER) : "");
                cDelDate.setCellStyle(dateStyle);

                row.createCell(3).setCellValue(sanitizeForExcel(req.getRequesterName()));
                row.createCell(4).setCellValue(sanitizeForExcel(req.getDepartment()));

                Cell cPrio = row.createCell(5);
                cPrio.setCellValue(req.getPriority() != null ? req.getPriority().name() : "");
                cPrio.setCellStyle(centerStyle);

                Cell cStat = row.createCell(6);
                cStat.setCellValue(req.getStatus() != null ? req.getStatus().name() : "");
                cStat.setCellStyle(centerStyle);

                row.createCell(7).setCellValue(sanitizeForExcel(req.getSupplierName()));

                Cell cAmt = row.createCell(8);
                cAmt.setCellValue(req.getTotalAmount() != null ? req.getTotalAmount().doubleValue() : 0.0);
                cAmt.setCellStyle(currencyStyle);

                Cell cItemCnt = row.createCell(9);
                cItemCnt.setCellValue(req.getItems() != null ? req.getItems().size() : 0);
                cItemCnt.setCellStyle(centerStyle);

                row.createCell(10).setCellValue(sanitizeForExcel(req.getBusinessJustification()));

                if (req.getTotalAmount() != null) {
                    sumTotal = sumTotal.add(req.getTotalAmount());
                }
            }

            Row totalRow = dataSheet.createRow(rowIdx);
            Cell cTotLabel = totalRow.createCell(7);
            cTotLabel.setCellValue("Total Value:");
            cTotLabel.setCellStyle(boldStyle);

            Cell cTotVal = totalRow.createCell(8);
            cTotVal.setCellValue(sumTotal.doubleValue());
            cTotVal.setCellStyle(totalStyle);

            for (int i = 0; i < columns.length; i++) {
                dataSheet.autoSizeColumn(i);
                int currentWidth = dataSheet.getColumnWidth(i);
                dataSheet.setColumnWidth(i, Math.max(currentWidth + 1000, 3200));
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new RuntimeException("Failed to generate requisitions Excel export", ex);
        }
    }
}
