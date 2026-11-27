package com.smartev.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.smartev.model.Booking;
import com.smartev.model.Charger;
import com.smartev.model.ChargingSession;
import com.smartev.model.ChargingStation;
import com.smartev.model.Payment;
import com.smartev.model.User;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

/**
 * Generates official PDF tax invoices for completed EV charging sessions.
 */
@Service
public class InvoicePdfService {

    public byte[] generateInvoicePdf(Booking booking,
                                     ChargingStation station,
                                     Charger charger,
                                     ChargingSession session,
                                     Payment payment,
                                     User user) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();

            // Fonts
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(17, 23, 19));
            Font subTitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(89, 99, 93));
            Font sectionTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(23, 59, 41));
            Font regularFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(17, 23, 19));
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new Color(17, 23, 19));
            Font monoFont = FontFactory.getFont(FontFactory.COURIER, 9, new Color(89, 99, 93));

            // Header Banner
            Paragraph header = new Paragraph("⚡ SMART EV CHARGING INTELLIGENCE", titleFont);
            header.setAlignment(Element.ALIGN_LEFT);
            document.add(header);

            Paragraph sub = new Paragraph("Autonomous Mobility Energy Network • Official Charging Invoice", subTitleFont);
            sub.setSpacingAfter(15);
            document.add(sub);

            // Metadata Table (Invoice #, Date, Status)
            PdfPTable metaTable = new PdfPTable(2);
            metaTable.setWidthPercentage(100);
            metaTable.setSpacingAfter(15);

            String invNo = (payment != null && payment.getInvoiceNumber() != null)
                    ? payment.getInvoiceNumber()
                    : "INV-SEV-" + booking.getBookingId();

            String paymentDateStr = (payment != null && payment.getPaymentDate() != null)
                    ? payment.getPaymentDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"))
                    : booking.getCreatedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));

            PdfPCell cell1 = new PdfPCell(new Phrase("INVOICE NO: " + invNo + "\nDATE: " + paymentDateStr, monoFont));
            cell1.setBorder(Rectangle.NO_BORDER);

            PdfPCell cell2 = new PdfPCell(new Phrase("STATUS: PAID (VERIFIED)\nBOOKING ID: #" + booking.getBookingId(), monoFont));
            cell2.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cell2.setBorder(Rectangle.NO_BORDER);

            metaTable.addCell(cell1);
            metaTable.addCell(cell2);
            document.add(metaTable);

            // Billed To & Station Details
            PdfPTable partiesTable = new PdfPTable(2);
            partiesTable.setWidthPercentage(100);
            partiesTable.setSpacingAfter(15);

            String userInfo = "BILLED TO:\n" + user.getName() + "\n" + user.getEmail()
                    + (user.getPhone() != null ? "\nPhone: " + user.getPhone() : "");
            PdfPCell userCell = new PdfPCell(new Phrase(userInfo, regularFont));
            userCell.setBackgroundColor(new Color(241, 242, 237));
            userCell.setPadding(8);
            userCell.setBorderColor(new Color(201, 206, 197));

            String stationInfo = "STATION LOCATION:\n" + station.getStationName() + "\n"
                    + station.getAddress() + "\nCity: " + station.getLocation() + "\nContact: " + station.getContactNumber();
            PdfPCell stationCell = new PdfPCell(new Phrase(stationInfo, regularFont));
            stationCell.setBackgroundColor(new Color(241, 242, 237));
            stationCell.setPadding(8);
            stationCell.setBorderColor(new Color(201, 206, 197));

            partiesTable.addCell(userCell);
            partiesTable.addCell(stationCell);
            document.add(partiesTable);

            // Line Items Table
            Paragraph detailsHeading = new Paragraph("CHARGING TELEMETRY & TARIFF BREAKDOWN", sectionTitleFont);
            detailsHeading.setSpacingAfter(8);
            document.add(detailsHeading);

            PdfPTable itemTable = new PdfPTable(4);
            itemTable.setWidthPercentage(100);
            itemTable.setWidths(new float[]{40, 20, 20, 20});
            itemTable.setSpacingAfter(15);

            // Table Header
            String[] headers = {"Description", "Rate", "Quantity", "Amount (INR)"};
            for (String h : headers) {
                PdfPCell th = new PdfPCell(new Phrase(h, boldFont));
                th.setBackgroundColor(new Color(230, 233, 226));
                th.setPadding(6);
                th.setBorderColor(new Color(201, 206, 197));
                itemTable.addCell(th);
            }

            double energy = (session != null) ? session.getEnergyConsumed() : 0.0;
            double rate = (charger != null) ? charger.getPricePerKwh() : 15.0;
            double total = (payment != null) ? payment.getAmount() : (session != null ? session.getTotalCost() : 0.0);
            double duration = (session != null) ? session.getChargingDuration() : 0.0;

            String desc = "EV Dispensed Energy - Charger " + (charger != null ? charger.getChargerNumber() : "Unit")
                    + " (" + (charger != null ? charger.getChargerType().label() : "DC") + ")\n"
                    + "Session Duration: " + Math.round(duration) + " minutes";

            PdfPCell cDesc = new PdfPCell(new Phrase(desc, regularFont));
            cDesc.setPadding(6);
            cDesc.setBorderColor(new Color(201, 206, 197));

            PdfPCell cRate = new PdfPCell(new Phrase("Rs. " + rate + " / kWh", regularFont));
            cRate.setPadding(6);
            cRate.setBorderColor(new Color(201, 206, 197));

            PdfPCell cQty = new PdfPCell(new Phrase(String.format("%.2f kWh", energy), regularFont));
            cQty.setPadding(6);
            cQty.setBorderColor(new Color(201, 206, 197));

            PdfPCell cAmt = new PdfPCell(new Phrase(String.format("Rs. %.2f", total), boldFont));
            cAmt.setPadding(6);
            cAmt.setBorderColor(new Color(201, 206, 197));

            itemTable.addCell(cDesc);
            itemTable.addCell(cRate);
            itemTable.addCell(cQty);
            itemTable.addCell(cAmt);

            // Total Row
            PdfPCell emptyCell = new PdfPCell(new Phrase("TOTAL AMOUNT PAID", boldFont));
            emptyCell.setColspan(3);
            emptyCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            emptyCell.setPadding(6);
            emptyCell.setBackgroundColor(new Color(230, 233, 226));
            emptyCell.setBorderColor(new Color(201, 206, 197));

            PdfPCell totalCell = new PdfPCell(new Phrase(String.format("Rs. %.2f", total), titleFont));
            totalCell.setPadding(6);
            totalCell.setBackgroundColor(new Color(69, 229, 47, 50));
            totalCell.setBorderColor(new Color(201, 206, 197));

            itemTable.addCell(emptyCell);
            itemTable.addCell(totalCell);
            document.add(itemTable);

            // Payment Details
            if (payment != null) {
                PdfPTable payTable = new PdfPTable(2);
                payTable.setWidthPercentage(100);
                payTable.setSpacingAfter(20);

                PdfPCell pCell1 = new PdfPCell(new Phrase("PAYMENT METHOD: " + payment.getPaymentMethod().name()
                        + "\nTRANSACTION REF: " + payment.getReference(), monoFont));
                pCell1.setBorder(Rectangle.NO_BORDER);

                PdfPCell pCell2 = new PdfPCell(new Phrase("VERIFICATION: SUCCESSFUL\nEST. CO2 SAVED: "
                        + String.format("%.2f kg CO2", energy * 0.82), monoFont));
                pCell2.setHorizontalAlignment(Element.ALIGN_RIGHT);
                pCell2.setBorder(Rectangle.NO_BORDER);

                payTable.addCell(pCell1);
                payTable.addCell(pCell2);
                document.add(payTable);
            }

            // Footer
            Paragraph footer = new Paragraph("Smart EV Charging Platform • Clean Energy Mobility Initiative • System Generated Invoice", monoFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF invoice: " + e.getMessage(), e);
        }
    }
}
