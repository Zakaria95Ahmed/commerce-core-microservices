package com.ecommerce.currency.web;

import com.ecommerce.currency.application.CurrencyService;
import com.ecommerce.currency.web.dto.CurrencyDtos.CurrencyRateResponse;
import com.ecommerce.currency.web.dto.CurrencyDtos.UpdateCurrencyRateRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CurrencyController {

    private final CurrencyService currencyService;

    public CurrencyController(CurrencyService currencyService) {
        this.currencyService = currencyService;
    }

    @GetMapping("/api/v1/currencies")
    public List<CurrencyRateResponse> listActiveCurrencies(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return currencyService.listActive(acceptLanguage);
    }

    @GetMapping("/api/v1/admin/currencies")
    @PreAuthorize("hasAuthority('currency:manage')")
    public List<CurrencyRateResponse> listAllCurrencies(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return currencyService.listAll(acceptLanguage);
    }

    @PutMapping("/api/v1/admin/currencies/{code}")
    @PreAuthorize("hasAuthority('currency:manage')")
    public CurrencyRateResponse updateCurrencyRate(
            @PathVariable("code") String code,
            @Valid @RequestBody UpdateCurrencyRateRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return currencyService.updateRate(code, request, acceptLanguage);
    }
}