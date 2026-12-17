package com.ecommerce.ordering.application;

import com.ecommerce.ordering.api.InvoiceStoreInfoPort;
import com.ecommerce.ordering.api.InvoiceStoreInfoPort.InvoiceStoreInfo;
import com.ecommerce.ordering.domain.entity.CustomerOrder;
import com.ecommerce.ordering.infrastructure.invoice.OrderInvoicePdfGenerator;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class OrderInvoiceService {

    public record InvoicePdfPayload(String fileName, byte[] pdfBytes) {
    }

    private final EntityManager entityManager;
    private final OrderInvoicePdfGenerator pdfGenerator;
    private final ObjectProvider<InvoiceStoreInfoPort> storeInfoProvider;

    public OrderInvoiceService(
            EntityManager entityManager,
            OrderInvoicePdfGenerator pdfGenerator,
            ObjectProvider<InvoiceStoreInfoPort> storeInfoProvider
    ) {
        this.entityManager = entityManager;
        this.pdfGenerator = pdfGenerator;
        this.storeInfoProvider = storeInfoProvider;
    }

    public InvoicePdfPayload generateAdminInvoice(UUID orderId, String acceptLanguage) {
        CustomerOrder order = findOrderWithItemsById(orderId);
        return render(order, acceptLanguage);
    }

    public InvoicePdfPayload generateMyOrderInvoice(UUID orderId, AuthenticatedUser currentUser, String acceptLanguage) {
        CustomerOrder order = findOrderWithItemsById(orderId);
        if (order.isDeleted()) {
            throw new DomainException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found");
        }
        if (order.getCustomerUserId() == null || !order.getCustomerUserId().equals(currentUser.userId())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have access to this order invoice");
        }
        return render(order, acceptLanguage);
    }

    public InvoicePdfPayload generateTrackedInvoice(UUID trackingCode, String acceptLanguage) {
        List<CustomerOrder> list = entityManager.createQuery(
                        "SELECT DISTINCT o FROM CustomerOrder o LEFT JOIN FETCH o.items " +
                                "WHERE o.trackingCode = :code AND o.deletedAt IS NULL",
                        CustomerOrder.class
                )
                .setParameter("code", trackingCode)
                .getResultList();
        if (list.isEmpty()) {
            throw new DomainException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found");
        }
        return render(list.get(0), acceptLanguage);
    }

    private CustomerOrder findOrderWithItemsById(UUID orderId) {
        List<CustomerOrder> list = entityManager.createQuery(
                        "SELECT DISTINCT o FROM CustomerOrder o LEFT JOIN FETCH o.items WHERE o.id = :id",
                        CustomerOrder.class
                )
                .setParameter("id", orderId)
                .getResultList();
        if (list.isEmpty()) {
            throw new DomainException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found");
        }
        return list.get(0);
    }

    private InvoicePdfPayload render(CustomerOrder order, String acceptLanguage) {
        String locale = (acceptLanguage != null && acceptLanguage.trim().toLowerCase(Locale.ROOT).startsWith("en"))
                ? "en"
                : "ar";
        InvoiceStoreInfoPort port = storeInfoProvider == null ? null : storeInfoProvider.getIfAvailable();
        InvoiceStoreInfo storeInfo = port != null ? port.loadStoreInfo() : InvoiceStoreInfo.defaults();

        try {
            byte[] bytes = pdfGenerator.generatePdf(order, storeInfo, locale);
            String safeNumber = order.getOrderNumber().replaceAll("[^A-Za-z0-9_-]", "");
            return new InvoicePdfPayload("invoice-" + safeNumber + ".pdf", bytes);
        } catch (IOException ex) {
            throw new DomainException(HttpStatus.INTERNAL_SERVER_ERROR, "INVOICE_GENERATION_FAILED", ex.getMessage());
        }
    }
}