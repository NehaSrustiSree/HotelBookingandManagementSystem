package com.hotel.booking.service;

import com.hotel.booking.model.Invoice;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.InvoiceRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Service
public class InvoiceService {
    private final InvoiceRepository invoices;
    private final UserService userService;

    public InvoiceService(InvoiceRepository invoices, UserService userService) {
        this.invoices = invoices;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public byte[] download(String email, String reference) {
        UserAccount customer = userService.requireByEmail(email);
        Invoice invoice = invoices.findDetailedByBookingReference(reference)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice not found"));
        if (!invoice.getBooking().getCustomer().getId().equals(customer.getId())
                && customer.getRoles().stream().noneMatch(role -> role.getName().equals("ADMIN"))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot download this invoice");
        }
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
                PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
                content.beginText();
                content.setFont(bold, 22);
                content.newLineAtOffset(60, 740);
                content.showText("AURELIA HOTEL - INVOICE");
                content.setFont(regular, 12);
                content.newLineAtOffset(0, -48);
                content.showText("Invoice: " + invoice.getInvoiceNumber());
                content.newLineAtOffset(0, -22);
                content.showText("Booking reference: " + invoice.getBooking().getBookingReference());
                content.newLineAtOffset(0, -22);
                content.showText("Guest: " + safe(invoice.getBooking().getCustomer().getFullName()));
                content.newLineAtOffset(0, -22);
                content.showText("Room: " + invoice.getBooking().getRoom().getRoomNumber() + " - "
                        + safe(invoice.getBooking().getRoom().getCategory().getName()));
                content.newLineAtOffset(0, -22);
                content.showText("Stay: " + invoice.getBooking().getCheckIn() + " to " + invoice.getBooking().getCheckOut());
                content.newLineAtOffset(0, -22);
                content.showText("Issued: " + invoice.getIssuedAt().format(DateTimeFormatter.ISO_LOCAL_DATE));
                content.newLineAtOffset(0, -40);
                content.setFont(bold, 15);
                content.showText("Stay total: " + invoice.getAmount() + " " + invoice.getBooking().getCurrency());
                content.endText();
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not generate invoice PDF", exception);
        }
    }

    private String safe(String value) {
        return value.replaceAll("[^\\x20-\\x7E]", "");
    }
}
