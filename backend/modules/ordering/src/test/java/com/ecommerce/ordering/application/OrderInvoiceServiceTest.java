package com.ecommerce.ordering.application;

import com.ecommerce.ordering.domain.entity.CustomerOrder;
import com.ecommerce.ordering.domain.model.PaymentMethod;
import com.ecommerce.ordering.domain.model.PaymentStatus;
import com.ecommerce.ordering.infrastructure.invoice.OrderInvoicePdfGenerator;
import com.ecommerce.sharedkernel.money.Money;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderInvoiceServiceTest {

    @SuppressWarnings("unchecked")
    @Test
    void shouldRejectIdorAttemptWhenDownloadingAnotherCustomersInvoice() {
        UUID ownerId = UUID.randomUUID();
        UUID intruderId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        CustomerOrder order = CustomerOrder.place(
                orderId, "ORD-2026-9999", ownerId,
                "Owner User", "owner@example.com", "01000000000",
                "Cairo", "Street 1", null,
                PaymentMethod.COD, PaymentStatus.COD_PENDING, null,
                null, Money.of(BigDecimal.ZERO, "EGP"),
                Money.of(new BigDecimal("100.00"), "EGP"),
                Money.of(BigDecimal.ZERO, "EGP"),
                Money.of(new BigDecimal("14.00"), "EGP"),
                Money.of(new BigDecimal("114.00"), "EGP"),
                null, "owner", Instant.now()
        );

        EntityManager em = mock(EntityManager.class);
        TypedQuery<CustomerOrder> query = mock(TypedQuery.class);
        when(em.createQuery(anyString(), eq(CustomerOrder.class))).thenReturn(query);
        when(query.setParameter("id", orderId)).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(order));

        OrderInvoiceService service = new OrderInvoiceService(em, new OrderInvoicePdfGenerator(), null);
        AuthenticatedUser intruder = new AuthenticatedUser(intruderId, "intruder", Set.of("CUSTOMER"), Set.of());

        assertThatThrownBy(() -> service.generateMyOrderInvoice(orderId, intruder, "ar"))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException de = (DomainException) ex;
                    org.assertj.core.api.Assertions.assertThat(de.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                });
    }
}