package com.ecommerce.ordering.web;

import com.ecommerce.ordering.application.OrderInvoiceService;
import com.ecommerce.ordering.application.OrderInvoiceService.InvoicePdfPayload;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
public class OrderInvoiceController {

    private final OrderInvoiceService invoiceService;

    public OrderInvoiceController(OrderInvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping(value = "/api/v1/admin/orders/{id}/invoice.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAuthority('order:read')")
    public ResponseEntity<byte[]> downloadAdminInvoice(
            @PathVariable("id") UUID id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return toPdfResponse(invoiceService.generateAdminInvoice(id, acceptLanguage));
    }

    @GetMapping(value = "/api/v1/orders/my/{id}/invoice.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadMyOrderInvoice(
            @PathVariable("id") UUID id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        AuthenticatedUser current = AuthenticatedUser.current()
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"));
        return toPdfResponse(invoiceService.generateMyOrderInvoice(id, current, acceptLanguage));
    }

    @GetMapping(value = "/api/v1/orders/track/{trackingCode}/invoice.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadTrackedOrderInvoice(
            @PathVariable("trackingCode") UUID trackingCode,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return toPdfResponse(invoiceService.generateTrackedInvoice(trackingCode, acceptLanguage));
    }

    private static ResponseEntity<byte[]> toPdfResponse(InvoicePdfPayload payload) {
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(payload.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(payload.pdfBytes());
    }
}