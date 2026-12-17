package com.ecommerce.inventory;

import com.ecommerce.inventory.api.InventoryStockPort;
import com.ecommerce.inventory.api.InventoryStockPort.ProductStockSnapshot;
import com.ecommerce.inventory.application.InventoryService;
import com.ecommerce.inventory.domain.entity.StockMovement;
import com.ecommerce.inventory.domain.model.StockMovementType;
import com.ecommerce.inventory.infrastructure.persistence.StockMovementRepository;
import com.ecommerce.inventory.web.dto.InventoryDtos.RecordStockMovementRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private StockMovementRepository repository;

    @Mock
    private InventoryStockPort stockPort;

    private InventoryService service;

    @BeforeEach
    void setUp() {
        service = new InventoryService(repository, stockPort);
    }

    @Test
    void shouldApplyNegativeDeltaForStockOutMovement() {
        UUID prodId = UUID.randomUUID();
        when(stockPort.adjustProductStock(prodId, -5)).thenReturn(
                new ProductStockSnapshot(prodId, "SW-001", "ساعة ذكية", "Smart Watch", 20)
        );
        when(repository.save(any(StockMovement.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.recordMovement(
                new RecordStockMovementRequest(prodId, StockMovementType.STOCK_OUT, 5, "DMG-01", "Damaged units"),
                "ar"
        );

        assertThat(res.quantityDelta()).isEqualTo(-5);
        assertThat(res.balanceAfter()).isEqualTo(20);
        verify(stockPort).adjustProductStock(prodId, -5);
    }
}