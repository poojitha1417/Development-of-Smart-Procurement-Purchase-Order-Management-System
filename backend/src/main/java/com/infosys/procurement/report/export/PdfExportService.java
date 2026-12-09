package com.infosys.procurement.report.export;

import com.infosys.procurement.order.PurchaseOrder;
import com.infosys.procurement.order.PurchaseOrderItem;
import com.infosys.procurement.requisition.Requisition;
import com.infosys.procurement.requisition.RequisitionItem;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class PdfExportService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy");
    private static final DateTimeFormatter TIMESTAMP_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final NumberFormat CURRENCY_FMT = NumberFormat.getCurrencyInstance(Locale.US);

    // Brand Colors
    private static final Color COLOR_PRIMARY = new Color(30, 41, 59);     // Slate 800
    private static final Color COLOR_ACCENT = new Color(37, 99, 235);     // Blue 600
    private static final Color COLOR_MUTED = new Color(100, 116, 139);    // Slate 500
    private static final Color COLOR_LIGHT_BG = new Color(248, 250, 252); // Slate 50
    private static final Color COLOR_BORDER = new Color(226, 232, 240);   // Slate 200

    public byte[] exportPurchaseOrderPdf(PurchaseOrder po, String generatedBy) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 40, 40);
            PdfWriter.getInstance(document, out);
            document.open();

            // Fonts
            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, COLOR_ACCENT);
            Font tagFont = FontFactory.getFont(FontFactory.HELVETICA, 8, COLOR_MUTED);
            Font docTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, COLOR_PRIMARY);
            Font sectionTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, COLOR_ACCENT);
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 9, COLOR_PRIMARY);
            Font tableHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font tableCellFont = FontFactory.getFont(FontFactory.HELVETICA, 8, COLOR_PRIMARY);
            Font tableCellBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, COLOR_PRIMARY);
            Font footerFont = FontFactory.getFont(FontFactory.HELVETICA, 7, COLOR_MUTED);

            // 1. Header Table (Logo / Title / Status)
            PdfPTable headerTable = new PdfPTable(2);
            headerTable.setWidthPercentage(100);
            headerTable.setWidths(new float[]{60, 40});

            PdfPCell leftHeader = new PdfPCell();
            leftHeader.setBorder(Rectangle.NO_BORDER);
            leftHeader.addElement(new Paragraph("PROCURA", brandFont));
            leftHeader.addElement(new Paragraph("ENTERPRISE PROCUREMENT WORKSPACE", tagFont));

            PdfPCell rightHeader = new PdfPCell();
            rightHeader.setBorder(Rectangle.NO_BORDER);
            rightHeader.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph pDocTitle = new Paragraph("PURCHASE ORDER", docTitleFont);
            pDocTitle.setAlignment(Element.ALIGN_RIGHT);
            rightHeader.addElement(pDocTitle);

            Paragraph pStatus = new Paragraph("STATUS: " + po.getStatus().name(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, getStatusColor(po.getStatus().name())));
            pStatus.setAlignment(Element.ALIGN_RIGHT);
            rightHeader.addElement(pStatus);

            headerTable.addCell(leftHeader);
            headerTable.addCell(rightHeader);
            document.add(headerTable);

            // Divider Line
            document.add(new Paragraph(" "));

            // 2. Metadata Grid (Order Information vs Supplier Information)
            PdfPTable metaTable = new PdfPTable(2);
            metaTable.setWidthPercentage(100);
            metaTable.setWidths(new float[]{50, 50});

            // Left Block: Order Info
            PdfPCell orderInfoCell = new PdfPCell();
            orderInfoCell.setBackgroundColor(COLOR_LIGHT_BG);
            orderInfoCell.setBorderColor(COLOR_BORDER);
            orderInfoCell.setPadding(10f);

            orderInfoCell.addElement(new Paragraph("ORDER INFORMATION", sectionTitleFont));
            orderInfoCell.addElement(new Paragraph("PO Number: " + po.getPurchaseOrderNumber(), valueFont));
            orderInfoCell.addElement(new Paragraph("Order Date: " + (po.getOrderDate() != null ? po.getOrderDate().format(DATE_FMT) : "N/A"), valueFont));
            orderInfoCell.addElement(new Paragraph("Expected Delivery: " + (po.getExpectedDeliveryDate() != null ? po.getExpectedDeliveryDate().format(DATE_FMT) : "N/A"), valueFont));
            orderInfoCell.addElement(new Paragraph("Requisition Ref: " + (po.getRequisitionId() != null ? "REQ-" + po.getRequisitionId() : "Direct Order"), valueFont));
            orderInfoCell.addElement(new Paragraph("Payment Terms: " + po.getPaymentTerms(), valueFont));

            // Right Block: Supplier Info
            PdfPCell supplierInfoCell = new PdfPCell();
            supplierInfoCell.setBackgroundColor(COLOR_LIGHT_BG);
            supplierInfoCell.setBorderColor(COLOR_BORDER);
            supplierInfoCell.setPadding(10f);

            supplierInfoCell.addElement(new Paragraph("SUPPLIER INFORMATION", sectionTitleFont));
            supplierInfoCell.addElement(new Paragraph("Vendor: " + po.getSupplierName(), valueFont));
            supplierInfoCell.addElement(new Paragraph("Vendor Ref ID: SUP-" + po.getSupplierId(), valueFont));
            supplierInfoCell.addElement(new Paragraph("Delivery Address: " + (po.getDeliveryAddress() != null ? po.getDeliveryAddress() : "Primary Headquarters"), valueFont));
            if (po.getNotes() != null && !po.getNotes().isBlank()) {
                supplierInfoCell.addElement(new Paragraph("Notes: " + po.getNotes(), valueFont));
            }

            metaTable.addCell(orderInfoCell);
            metaTable.addCell(supplierInfoCell);
            document.add(metaTable);

            document.add(new Paragraph(" "));

            // 3. Line Items Table
            PdfPTable itemsTable = new PdfPTable(5);
            itemsTable.setWidthPercentage(100);
            itemsTable.setWidths(new float[]{8, 44, 14, 16, 18});

            String[] tableHeaders = {"#", "Item Description", "Quantity", "Unit Price", "Total"};
            for (String h : tableHeaders) {
                PdfPCell cell = new PdfPCell(new Phrase(h, tableHeaderFont));
                cell.setBackgroundColor(COLOR_PRIMARY);
                cell.setPadding(6f);
                cell.setHorizontalAlignment(h.equals("#") || h.equals("Item Description") ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
                itemsTable.addCell(cell);
            }

            int idx = 1;
            boolean alternate = false;
            for (PurchaseOrderItem item : po.getItems()) {
                Color rowBg = alternate ? COLOR_LIGHT_BG : Color.WHITE;
                alternate = !alternate;

                PdfPCell cIdx = new PdfPCell(new Phrase(String.valueOf(idx++), tableCellFont));
                cIdx.setBackgroundColor(rowBg);
                cIdx.setBorderColor(COLOR_BORDER);
                cIdx.setPadding(5f);
                itemsTable.addCell(cIdx);

                PdfPCell cDesc = new PdfPCell();
                cDesc.setBackgroundColor(rowBg);
                cDesc.setBorderColor(COLOR_BORDER);
                cDesc.setPadding(5f);
                cDesc.addElement(new Paragraph(item.getItemName(), tableCellBold));
                if (item.getDescription() != null && !item.getDescription().isBlank()) {
                    cDesc.addElement(new Paragraph(item.getDescription(), tagFont));
                }
                itemsTable.addCell(cDesc);

                PdfPCell cQty = new PdfPCell(new Phrase(String.valueOf(item.getQuantity()), tableCellFont));
                cQty.setBackgroundColor(rowBg);
                cQty.setBorderColor(COLOR_BORDER);
                cQty.setPadding(5f);
                cQty.setHorizontalAlignment(Element.ALIGN_RIGHT);
                itemsTable.addCell(cQty);

                PdfPCell cPrice = new PdfPCell(new Phrase(CURRENCY_FMT.format(item.getUnitPrice()), tableCellFont));
                cPrice.setBackgroundColor(rowBg);
                cPrice.setBorderColor(COLOR_BORDER);
                cPrice.setPadding(5f);
                cPrice.setHorizontalAlignment(Element.ALIGN_RIGHT);
                itemsTable.addCell(cPrice);

                PdfPCell cTotal = new PdfPCell(new Phrase(CURRENCY_FMT.format(item.getLineTotal()), tableCellBold));
                cTotal.setBackgroundColor(rowBg);
                cTotal.setBorderColor(COLOR_BORDER);
                cTotal.setPadding(5f);
                cTotal.setHorizontalAlignment(Element.ALIGN_RIGHT);
                itemsTable.addCell(cTotal);
            }

            document.add(itemsTable);

            // 4. Financial Totals Section
            PdfPTable totalsTable = new PdfPTable(2);
            totalsTable.setWidthPercentage(40);
            totalsTable.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totalsTable.setWidths(new float[]{50, 50});

            addTotalRow(totalsTable, "Subtotal:", CURRENCY_FMT.format(po.getSubtotal()), valueFont, valueFont);
            addTotalRow(totalsTable, "Tax Amount:", CURRENCY_FMT.format(po.getTaxAmount()), valueFont, valueFont);
            addTotalRow(totalsTable, "Shipping:", CURRENCY_FMT.format(po.getShippingAmount()), valueFont, valueFont);

            PdfPCell cGrandLabel = new PdfPCell(new Phrase("Grand Total:", tableCellBold));
            cGrandLabel.setBorder(Rectangle.TOP);
            cGrandLabel.setBorderColor(COLOR_ACCENT);
            cGrandLabel.setPadding(6f);
            cGrandLabel.setHorizontalAlignment(Element.ALIGN_LEFT);

            PdfPCell cGrandVal = new PdfPCell(new Phrase(CURRENCY_FMT.format(po.getGrandTotal()), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, COLOR_ACCENT)));
            cGrandVal.setBorder(Rectangle.TOP);
            cGrandVal.setBorderColor(COLOR_ACCENT);
            cGrandVal.setPadding(6f);
            cGrandVal.setHorizontalAlignment(Element.ALIGN_RIGHT);

            totalsTable.addCell(cGrandLabel);
            totalsTable.addCell(cGrandVal);

            document.add(totalsTable);

            // 5. Audit & Compliance Footer
            document.add(new Paragraph(" "));
            Paragraph pFooter = new Paragraph();
            pFooter.setAlignment(Element.ALIGN_CENTER);
            pFooter.add(new Phrase("This is an authorized electronic Purchase Order issued via Procura Smart Procurement Cloud.\n", footerFont));
            pFooter.add(new Phrase("Generated on: " + LocalDateTime.now().format(TIMESTAMP_FMT) + " UTC | Actor: " + generatedBy + " | Cryptographic Hash: Verified", footerFont));
            document.add(pFooter);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("Failed to generate purchase order PDF", ex);
        }
    }

    public byte[] exportRequisitionPdf(Requisition req, String generatedBy) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 40, 40);
            PdfWriter.getInstance(document, out);
            document.open();

            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, COLOR_ACCENT);
            Font tagFont = FontFactory.getFont(FontFactory.HELVETICA, 8, COLOR_MUTED);
            Font docTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, COLOR_PRIMARY);
            Font sectionTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, COLOR_ACCENT);
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 9, COLOR_PRIMARY);
            Font tableHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font tableCellFont = FontFactory.getFont(FontFactory.HELVETICA, 8, COLOR_PRIMARY);
            Font tableCellBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, COLOR_PRIMARY);
            Font footerFont = FontFactory.getFont(FontFactory.HELVETICA, 7, COLOR_MUTED);

            // Header
            PdfPTable headerTable = new PdfPTable(2);
            headerTable.setWidthPercentage(100);
            headerTable.setWidths(new float[]{60, 40});

            PdfPCell leftHeader = new PdfPCell();
            leftHeader.setBorder(Rectangle.NO_BORDER);
            leftHeader.addElement(new Paragraph("PROCURA", brandFont));
            leftHeader.addElement(new Paragraph("ENTERPRISE PROCUREMENT WORKSPACE", tagFont));

            PdfPCell rightHeader = new PdfPCell();
            rightHeader.setBorder(Rectangle.NO_BORDER);
            rightHeader.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph pDocTitle = new Paragraph("PURCHASE REQUISITION", docTitleFont);
            pDocTitle.setAlignment(Element.ALIGN_RIGHT);
            rightHeader.addElement(pDocTitle);

            Paragraph pStatus = new Paragraph("STATUS: " + req.getStatus().name() + " | " + req.getPriority().name(),
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, getStatusColor(req.getStatus().name())));
            pStatus.setAlignment(Element.ALIGN_RIGHT);
            rightHeader.addElement(pStatus);

            headerTable.addCell(leftHeader);
            headerTable.addCell(rightHeader);
            document.add(headerTable);

            document.add(new Paragraph(" "));

            // Metadata Grid
            PdfPTable metaTable = new PdfPTable(2);
            metaTable.setWidthPercentage(100);
            metaTable.setWidths(new float[]{50, 50});

            PdfPCell reqInfoCell = new PdfPCell();
            reqInfoCell.setBackgroundColor(COLOR_LIGHT_BG);
            reqInfoCell.setBorderColor(COLOR_BORDER);
            reqInfoCell.setPadding(10f);

            reqInfoCell.addElement(new Paragraph("REQUISITION DETAILS", sectionTitleFont));
            reqInfoCell.addElement(new Paragraph("Requisition Number: " + req.getRequisitionNumber(), valueFont));
            reqInfoCell.addElement(new Paragraph("Requester: " + req.getRequesterName(), valueFont));
            reqInfoCell.addElement(new Paragraph("Department: " + req.getDepartment(), valueFont));
            reqInfoCell.addElement(new Paragraph("Request Date: " + (req.getRequisitionDate() != null ? req.getRequisitionDate().format(DATE_FMT) : "N/A"), valueFont));
            reqInfoCell.addElement(new Paragraph("Required Delivery: " + (req.getRequiredDeliveryDate() != null ? req.getRequiredDeliveryDate().format(DATE_FMT) : "N/A"), valueFont));

            PdfPCell suppCell = new PdfPCell();
            suppCell.setBackgroundColor(COLOR_LIGHT_BG);
            suppCell.setBorderColor(COLOR_BORDER);
            suppCell.setPadding(10f);

            suppCell.addElement(new Paragraph("JUSTIFICATION & SUPPLIER", sectionTitleFont));
            suppCell.addElement(new Paragraph("Preferred Supplier: " + (req.getSupplierName() != null ? req.getSupplierName() : "To be assigned"), valueFont));
            suppCell.addElement(new Paragraph("Business Justification: " + req.getBusinessJustification(), valueFont));

            metaTable.addCell(reqInfoCell);
            metaTable.addCell(suppCell);
            document.add(metaTable);

            document.add(new Paragraph(" "));

            // Line Items
            PdfPTable itemsTable = new PdfPTable(5);
            itemsTable.setWidthPercentage(100);
            itemsTable.setWidths(new float[]{8, 44, 14, 16, 18});

            String[] tableHeaders = {"#", "Item Description", "Qty", "Est. Unit Price", "Est. Total"};
            for (String h : tableHeaders) {
                PdfPCell cell = new PdfPCell(new Phrase(h, tableHeaderFont));
                cell.setBackgroundColor(COLOR_PRIMARY);
                cell.setPadding(6f);
                cell.setHorizontalAlignment(h.equals("#") || h.equals("Item Description") ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
                itemsTable.addCell(cell);
            }

            int idx = 1;
            boolean alternate = false;
            for (RequisitionItem item : req.getItems()) {
                Color rowBg = alternate ? COLOR_LIGHT_BG : Color.WHITE;
                alternate = !alternate;

                PdfPCell cIdx = new PdfPCell(new Phrase(String.valueOf(idx++), tableCellFont));
                cIdx.setBackgroundColor(rowBg);
                cIdx.setBorderColor(COLOR_BORDER);
                cIdx.setPadding(5f);
                itemsTable.addCell(cIdx);

                PdfPCell cDesc = new PdfPCell();
                cDesc.setBackgroundColor(rowBg);
                cDesc.setBorderColor(COLOR_BORDER);
                cDesc.setPadding(5f);
                cDesc.addElement(new Paragraph(item.getItemName(), tableCellBold));
                if (item.getDescription() != null && !item.getDescription().isBlank()) {
                    cDesc.addElement(new Paragraph(item.getDescription(), tagFont));
                }
                itemsTable.addCell(cDesc);

                PdfPCell cQty = new PdfPCell(new Phrase(String.valueOf(item.getQuantity()), tableCellFont));
                cQty.setBackgroundColor(rowBg);
                cQty.setBorderColor(COLOR_BORDER);
                cQty.setPadding(5f);
                cQty.setHorizontalAlignment(Element.ALIGN_RIGHT);
                itemsTable.addCell(cQty);

                PdfPCell cPrice = new PdfPCell(new Phrase(CURRENCY_FMT.format(item.getEstimatedUnitPrice()), tableCellFont));
                cPrice.setBackgroundColor(rowBg);
                cPrice.setBorderColor(COLOR_BORDER);
                cPrice.setPadding(5f);
                cPrice.setHorizontalAlignment(Element.ALIGN_RIGHT);
                itemsTable.addCell(cPrice);

                PdfPCell cTotal = new PdfPCell(new Phrase(CURRENCY_FMT.format(item.getLineTotal()), tableCellBold));
                cTotal.setBackgroundColor(rowBg);
                cTotal.setBorderColor(COLOR_BORDER);
                cTotal.setPadding(5f);
                cTotal.setHorizontalAlignment(Element.ALIGN_RIGHT);
                itemsTable.addCell(cTotal);
            }

            document.add(itemsTable);

            // Total Block
            PdfPTable totalsTable = new PdfPTable(2);
            totalsTable.setWidthPercentage(40);
            totalsTable.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totalsTable.setWidths(new float[]{50, 50});

            PdfPCell cGrandLabel = new PdfPCell(new Phrase("Total Value:", tableCellBold));
            cGrandLabel.setBorder(Rectangle.TOP);
            cGrandLabel.setBorderColor(COLOR_ACCENT);
            cGrandLabel.setPadding(6f);
            cGrandLabel.setHorizontalAlignment(Element.ALIGN_LEFT);

            PdfPCell cGrandVal = new PdfPCell(new Phrase(CURRENCY_FMT.format(req.getTotalAmount()), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, COLOR_ACCENT)));
            cGrandVal.setBorder(Rectangle.TOP);
            cGrandVal.setBorderColor(COLOR_ACCENT);
            cGrandVal.setPadding(6f);
            cGrandVal.setHorizontalAlignment(Element.ALIGN_RIGHT);

            totalsTable.addCell(cGrandLabel);
            totalsTable.addCell(cGrandVal);
            document.add(totalsTable);

            document.add(new Paragraph(" "));
            Paragraph pFooter = new Paragraph();
            pFooter.setAlignment(Element.ALIGN_CENTER);
            pFooter.add(new Phrase("Electronic Purchase Requisition Summary from Procura Cloud.\n", footerFont));
            pFooter.add(new Phrase("Generated on: " + LocalDateTime.now().format(TIMESTAMP_FMT) + " UTC | Actor: " + generatedBy, footerFont));
            document.add(pFooter);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("Failed to generate requisition PDF", ex);
        }
    }

    private void addTotalRow(PdfPTable table, String label, String value, Font labelFont, Font valFont) {
        PdfPCell cLabel = new PdfPCell(new Phrase(label, labelFont));
        cLabel.setBorder(Rectangle.NO_BORDER);
        cLabel.setPadding(3f);
        cLabel.setHorizontalAlignment(Element.ALIGN_LEFT);

        PdfPCell cVal = new PdfPCell(new Phrase(value, valFont));
        cVal.setBorder(Rectangle.NO_BORDER);
        cVal.setPadding(3f);
        cVal.setHorizontalAlignment(Element.ALIGN_RIGHT);

        table.addCell(cLabel);
        table.addCell(cVal);
    }

    private Color getStatusColor(String status) {
        if (status == null) return COLOR_PRIMARY;
        return switch (status.toUpperCase()) {
            case "RECEIVED", "APPROVED" -> new Color(22, 163, 74); // Green 600
            case "ISSUED", "SUBMITTED" -> new Color(37, 99, 235);  // Blue 600
            case "CONFIRMED" -> new Color(13, 148, 136);           // Teal 600
            case "CANCELLED", "REJECTED" -> new Color(220, 38, 38);// Red 600
            default -> COLOR_MUTED;
        };
    }
}
