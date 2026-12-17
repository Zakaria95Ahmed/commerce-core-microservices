package com.ecommerce.payment.web;

import com.ecommerce.payment.application.PaymentGatewayService;
import com.ecommerce.payment.web.dto.PaymentDtos.PaymentProviderStatusResponse;
import com.ecommerce.payment.web.dto.PaymentDtos.WebhookAckResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentPublicController {

    private final PaymentGatewayService gatewayService;

    public PaymentPublicController(PaymentGatewayService gatewayService) {
        this.gatewayService = gatewayService;
    }

    @GetMapping("/providers/public")
    public List<PaymentProviderStatusResponse> listEnabledProviders() {
        return gatewayService.listEnabledPublicProviders();
    }

    @PostMapping("/webhooks/{provider}")
    public WebhookAckResponse receiveWebhook(
            @PathVariable("provider") String provider,
            @RequestBody String rawPayload,
            @RequestHeader Map<String, String> headers,
            @RequestParam Map<String, String> queryParams
    ) {
        return gatewayService.handleWebhook(provider, rawPayload, headers, queryParams);
    }
}