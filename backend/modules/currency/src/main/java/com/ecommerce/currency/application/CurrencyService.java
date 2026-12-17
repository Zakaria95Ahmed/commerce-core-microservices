package com.ecommerce.currency.application;

import com.ecommerce.currency.domain.entity.CurrencyRate;
import com.ecommerce.currency.infrastructure.persistence.CurrencyRateRepository;
import com.ecommerce.currency.web.dto.CurrencyDtos.CurrencyRateResponse;
import com.ecommerce.currency.web.dto.CurrencyDtos.UpdateCurrencyRateRequest;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class CurrencyService {

    private final CurrencyRateRepository repository;

    public CurrencyService(CurrencyRateRepository repository) {
        this.repository = repository;
    }

    public List<CurrencyRateResponse> listActive(String acceptLanguage) {
        String locale = normalizeLocale(acceptLanguage);
        return repository.findAllByActiveTrueOrderByBaseCurrencyDescCodeAsc().stream()
                .map(c -> toResponse(c, locale))
                .toList();
    }

    public List<CurrencyRateResponse> listAll(String acceptLanguage) {
        String locale = normalizeLocale(acceptLanguage);
        return repository.findAllByOrderByBaseCurrencyDescCodeAsc().stream()
                .map(c -> toResponse(c, locale))
                .toList();
    }

    @Transactional
    public CurrencyRateResponse updateRate(String code, UpdateCurrencyRateRequest req, String acceptLanguage) {
        CurrencyRate entity = repository.findById(code.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "CURRENCY_NOT_FOUND", "Currency not found"));
        entity.updateRate(req.rateFromBase(), req.active(), Instant.now());
        CurrencyRate saved = repository.save(entity);
        return toResponse(saved, normalizeLocale(acceptLanguage));
    }

    private static CurrencyRateResponse toResponse(CurrencyRate c, String locale) {
        boolean isEn = "en".equals(locale);
        return new CurrencyRateResponse(
                c.getCode(),
                isEn ? c.getNameEn() : c.getNameAr(),
                c.getNameAr(),
                c.getNameEn(),
                isEn ? c.getSymbolEn() : c.getSymbolAr(),
                c.getSymbolAr(),
                c.getSymbolEn(),
                c.getDecimalPlaces(),
                c.getRateFromBase(),
                c.isBaseCurrency(),
                c.isActive(),
                c.getUpdatedAt()
        );
    }

    private static String normalizeLocale(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) {
            return "ar";
        }
        return acceptLanguage.split(",")[0].trim().toLowerCase(Locale.ROOT).startsWith("en") ? "en" : "ar";
    }
}