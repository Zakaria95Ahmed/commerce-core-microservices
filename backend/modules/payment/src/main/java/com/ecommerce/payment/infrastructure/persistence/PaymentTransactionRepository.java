package com.ecommerce.payment.infrastructure.persistence;

import com.ecommerce.payment.domain.entity.PaymentTransaction;
import com.ecommerce.payment.domain.model.PaymentTransactionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {

    Optional<PaymentTransaction> findFirstByOrderIdOrderByCreatedAtDesc(UUID orderId);

    Optional<PaymentTransaction> findByProviderReference(String providerReference);

    List<PaymentTransaction> findTop50ByStatusAndCreatedAtBeforeOrderByCreatedAtAsc(
            PaymentTransactionStatus status,
            Instant cutoff
    );

    @Query("""
            SELECT t FROM PaymentTransaction t
            WHERE (:status IS NULL OR t.status = :status)
              AND (:q = ''
                   OR LOWER(t.orderNumber) LIKE CONCAT('%', :q, '%')
                   OR LOWER(t.providerReference) LIKE CONCAT('%', :q, '%'))
            ORDER BY t.createdAt DESC
            """)
    Page<PaymentTransaction> searchTransactions(
            @Param("q") String q,
            @Param("status") PaymentTransactionStatus status,
            Pageable pageable
    );
}