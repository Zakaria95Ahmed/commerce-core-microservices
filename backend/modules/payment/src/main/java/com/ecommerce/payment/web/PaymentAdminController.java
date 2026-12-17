package com.ecommerce.payment.web;

import com.ecommerce.payment.application.PaymentGatewayService;
import com.ecommerce.payment.application.PaymentService;
import com.ecommerce.payment.domain.model.PaymentTransactionStatus;
import com.ecommerce.payment.web.dto.PaymentDtos.PaymentProviderStatusResponse;
import com.ecommerce.payment.web.dto.PaymentDtos.PaymentTransactionPageResponse;
import com.ecommerce.payment.web.dto.PaymentDtos.PaymentTransactionResponse;
import com.ecommerce.payment.web.dto.PaymentDtos.ReconciliationSummaryResponse;
import com.ecommerce.payment.web.dto.PaymentDtos.RefundPaymentRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/payments")
public class PaymentAdminController {

    private final PaymentService paymentService;
    private final ObjectProvider<PaymentGatewayService> gatewayServiceProvider;

    public PaymentAdminController(
            PaymentService paymentService,
            ObjectProvider<PaymentGatewayService> gatewayServiceProvider
    ) {
        this.paymentService = paymentService;
        this.gatewayServiceProvider = gatewayServiceProvider;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('order:read')")
    public PaymentTransactionPageResponse listTransactions(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "status", required = false) PaymentTransactionStatus status,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "30") int size
    ) {
        return paymentService.listTransactions(q, status, page, size);
    }

    @GetMapping("/providers")
    @PreAuthorize("hasAnyAuthority('order:read', 'settings:manage')")
    public List<PaymentProviderStatusResponse> listProviders() {
        PaymentGatewayService svc = gatewayServiceProvider.getIfAvailable();
        return svc == null ? List.of() : svc.listAllProviders();
    }

    @PostMapping("/reconcile")
    @PreAuthorize("hasAuthority('order:status:update')")
    public ReconciliationSummaryResponse triggerReconciliation() {
        PaymentGatewayService svc = gatewayServiceProvider.getIfAvailable();
        if (svc == null) {
            return new ReconciliationSummaryResponse(0, 0, java.time.Instant.now());
        }
        return svc.reconcilePendingPayments();
    }

    @PostMapping("/{id}/refund")
    @PreAuthorize("hasAuthority('order:status:update')")
    public PaymentTransactionResponse refundTransaction(
            @PathVariable("id") UUID id,
            @Valid @RequestBody(required = false) RefundPaymentRequest request
    ) {
        String reason = request == null ? null : request.reason();
        return paymentService.refundById(id, reason);
    }
}