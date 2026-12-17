package com.ecommerce.erp;

import com.ecommerce.erp.api.ErpInventoryPort;
import com.ecommerce.erp.application.ErpService;
import com.ecommerce.erp.domain.entity.PurchaseOrder;
import com.ecommerce.erp.domain.entity.Supplier;
import com.ecommerce.erp.domain.model.PurchaseOrderStatus;
import com.ecommerce.erp.infrastructure.persistence.PurchaseOrderRepository;
import com.ecommerce.erp.infrastructure.persistence.SupplierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ErpServiceTest {

    @Mock
    private SupplierRepository supplierRepository;

    @Mock
    private PurchaseOrderRepository poRepository;

    @Mock
    private ErpInventoryPort inventoryPort;

    private ErpService erpService;

    @BeforeEach
    void setUp() {
        erpService = new ErpService(supplierRepository, poRepository, inventoryPort);
    }

    @Test
    void shouldAutoReceiveStockWhenPurchaseOrderTransitionsToReceived() {
        Instant now = Instant.now();
        Supplier supplier = Supplier.create("SUP-1", "مورد 1", "Supplier 1", null, null, null, null, now);
        PurchaseOrder po = PurchaseOrder.createDraft("PO-20261214-001", supplier, "EGP", null, "superadmin", now);
        UUID prodId = UUID.randomUUID();
        po.addItem(prodId, "SW-001", "Smart Watch", 15, new BigDecimal("1200.00"));
        po.transitionTo(PurchaseOrderStatus.ORDERED, now);

        when(poRepository.findWithDetailsById(po.getId())).thenReturn(Optional.of(po));
        when(poRepository.save(any(PurchaseOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = erpService.updatePurchaseOrderStatus(po.getId(), PurchaseOrderStatus.RECEIVED, "ar");

        assertThat(res.status()).isEqualTo(PurchaseOrderStatus.RECEIVED);
        assertThat(res.receivedAt()).isNotNull();
        verify(inventoryPort).receiveProductStock(prodId, 15, "PO-20261214-001", "admin");
    }
}