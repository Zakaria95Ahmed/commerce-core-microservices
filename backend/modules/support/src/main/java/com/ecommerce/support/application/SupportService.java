package com.ecommerce.support.application;

import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import com.ecommerce.support.domain.entity.SupportTicket;
import com.ecommerce.support.domain.entity.TicketReply;
import com.ecommerce.support.domain.model.TicketStatus;
import com.ecommerce.support.infrastructure.persistence.SupportTicketRepository;
import com.ecommerce.support.web.dto.SupportDtos.CreateTicketRequest;
import com.ecommerce.support.web.dto.SupportDtos.ReplyTicketRequest;
import com.ecommerce.support.web.dto.SupportDtos.SupportTicketPageResponse;
import com.ecommerce.support.web.dto.SupportDtos.SupportTicketResponse;
import com.ecommerce.support.web.dto.SupportDtos.TicketReplyResponse;
import com.ecommerce.support.web.dto.SupportDtos.UpdateTicketStatusRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class SupportService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);
    private final SupportTicketRepository repository;

    public SupportService(SupportTicketRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SupportTicketResponse createTicket(CreateTicketRequest req) {
        Instant now = Instant.now();
        String number = "TKT-" + DATE_FMT.format(now) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        SupportTicket ticket = SupportTicket.open(
                number,
                req.customerName(),
                req.customerEmail(),
                req.customerPhone(),
                req.orderNumber(),
                req.subject(),
                req.message(),
                req.priority(),
                now
        );
        return toResponse(repository.save(ticket), false);
    }

    public SupportTicketResponse trackTicket(UUID trackingCode) {
        SupportTicket ticket = repository.findWithRepliesByTrackingCode(trackingCode)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Support ticket not found"));
        return toResponse(ticket, true);
    }

    public SupportTicketPageResponse listAdminTickets(String q, TicketStatus status, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String cleanQ = (q == null || q.isBlank()) ? "" : q.trim().toLowerCase(Locale.ROOT);
        Page<UUID> idPage = repository.searchTicketIds(cleanQ, status, PageRequest.of(safePage, safeSize));
        Map<UUID, SupportTicket> byId = idPage.isEmpty()
                ? Map.of()
                : repository.findAllWithRepliesByIdIn(idPage.getContent()).stream()
                        .collect(Collectors.toMap(SupportTicket::getId, Function.identity()));
        List<SupportTicketResponse> items = idPage.getContent().stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .map(t -> toResponse(t, false))
                .toList();
        return new SupportTicketPageResponse(items, idPage.getNumber(), idPage.getSize(), idPage.getTotalElements(), idPage.getTotalPages());
    }

    @Transactional
    public SupportTicketResponse replyAsStaff(UUID ticketId, ReplyTicketRequest req) {
        SupportTicket ticket = repository.findWithRepliesById(ticketId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Support ticket not found"));
        String actor = AuthenticatedUser.current().map(AuthenticatedUser::username).orElse("support");
        ticket.addReply(actor, "STAFF", req.message(), Instant.now());
        return toResponse(repository.save(ticket), false);
    }

    @Transactional
    public SupportTicketResponse updateStatus(UUID ticketId, UpdateTicketStatusRequest req) {
        SupportTicket ticket = repository.findWithRepliesById(ticketId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Support ticket not found"));
        ticket.changeStatus(req.status(), Instant.now());
        return toResponse(repository.save(ticket), false);
    }

    private static SupportTicketResponse toResponse(SupportTicket t, boolean maskEmail) {
        List<TicketReplyResponse> replies = t.getReplies().stream()
                .sorted(Comparator.comparing(TicketReply::getCreatedAt))
                .map(r -> new TicketReplyResponse(r.getId(), r.getAuthorName(), r.getAuthorType(), r.getMessage(), r.getCreatedAt()))
                .toList();
        return new SupportTicketResponse(
                t.getId(),
                t.getTicketNumber(),
                t.getTrackingCode(),
                t.getCustomerName(),
                maskEmail ? mask(t.getCustomerEmail()) : t.getCustomerEmail(),
                t.getCustomerPhone(),
                t.getOrderNumber(),
                t.getSubject(),
                t.getMessage(),
                t.getStatus(),
                t.getPriority(),
                replies,
                t.getCreatedAt(),
                t.getUpdatedAt()
        );
    }

    private static String mask(String email) {
        int at = email.indexOf('@');
        return at <= 2 ? "***" + (at >= 0 ? email.substring(at) : "") : email.substring(0, 2) + "***" + email.substring(at);
    }
}