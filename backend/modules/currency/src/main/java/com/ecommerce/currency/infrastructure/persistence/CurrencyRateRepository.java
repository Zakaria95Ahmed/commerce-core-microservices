package com.ecommerce.currency.infrastructure.persistence;

import com.ecommerce.currency.domain.entity.CurrencyRate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CurrencyRateRepository extends JpaRepository<CurrencyRate, String> {

    List<CurrencyRate> findAllByActiveTrueOrderByBaseCurrencyDescCodeAsc();

    List<CurrencyRate> findAllByOrderByBaseCurrencyDescCodeAsc();
}