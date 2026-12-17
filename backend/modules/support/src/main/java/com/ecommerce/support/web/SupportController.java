package com.ecommerce.support.web;

import com.ecommerce.support.application.SupportService;
import com.ecommerce.support.domain.model.TicketStatus;
import com.ecommerce.support.web.dto.SupportDtos.CreateTicketRequest;
import com.ecommerce.support.web.dto.SupportDtos.ReplyTicketRequest;
import com.ecommerce.support.web.dto.SupportDtos.SupportTicketPageResponse;
import com.ecommerce.support.web.dto.SupportDtos.SupportTicketResponse;
import com.ecommerce.support.web.dto.SupportDtos.UpdateTicketStatusRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class SupportController {

    private final SupportService supportService;

    public SupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @PostMapping("/api/v1/support/tickets")
    public ResponseEntity<SupportTicketResponse> openTicket(@Valid @RequestBody CreateTicketRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(supportService.createTicket(request));
    }

    @GetMapping("/api/v1/support/tickets/track/{trackingCode}")
    public SupportTicketResponse trackTicket(@PathVariable("trackingCode") UUID trackingCode) {
        return supportService.trackTicket(trackingCode);
    }

    @GetMapping("/api/v1/admin/support/tickets")
    @PreAuthorize("hasAuthority('support:read')")
    public SupportTicketPageResponse listAdminTickets(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "status", required = false) TicketStatus status,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size
    ) {
        return supportService.listAdminTickets(q, status, page, size);
    }

    @PostMapping("/api/v1/admin/support/tickets/{id}/replies")
    @PreAuthorize("hasAuthority('support:reply')")
    public SupportTicketResponse replyToTicket(
            @PathVariable("id") UUID id,
            @Valid @RequestBody ReplyTicketRequest request
    ) {
        return supportService.replyAsStaff(id, request);
    }

    @PatchMapping("/api/v1/admin/support/tickets/{id}/status")
    @PreAuthorize("hasAuthority('support:reply')")
    public SupportTicketResponse updateTicketStatus(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateTicketStatusRequest request
    ) {
        return supportService.updateStatus(id, request);
    }
}