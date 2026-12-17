package com.ecommerce.erp.application;

import com.ecommerce.erp.api.ErpInventoryPort;
import com.ecommerce.erp.domain.entity.PurchaseOrder;
import com.ecommerce.erp.domain.entity.PurchaseOrderItem;
import com.ecommerce.erp.domain.entity.Supplier;
import com.ecommerce.erp.domain.model.PurchaseOrderStatus;
import com.ecommerce.erp.infrastructure.persistence.PurchaseOrderRepository;
import com.ecommerce.erp.infrastructure.persistence.SupplierRepository;
import com.ecommerce.erp.web.dto.ErpDtos.CreatePurchaseOrderItemRequest;
import com.ecommerce.erp.web.dto.ErpDtos.CreatePurchaseOrderRequest;
import com.ecommerce.erp.web.dto.ErpDtos.PurchaseOrderItemResponse;
import com.ecommerce.erp.web.dto.ErpDtos.PurchaseOrderResponse;
import com.ecommerce.erp.web.dto.ErpDtos.SaveSupplierRequest;
import com.ecommerce.erp.web.dto.ErpDtos.SupplierResponse;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ErpService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final SupplierRepository supplierRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final ErpInventoryPort inventoryPort;

    public ErpService(
            SupplierRepository supplierRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            ErpInventoryPort inventoryPort
    ) {
        this.supplierRepository = supplierRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.inventoryPort = inventoryPort;
    }

    public List<SupplierResponse> listSuppliers(String acceptLanguage) {
        String locale = normalizeLocale(acceptLanguage);
        return supplierRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(s -> toSupplierResponse(s, locale))
                .toList();
    }

    @Transactional
    public SupplierResponse createSupplier(SaveSupplierRequest req, String acceptLanguage) {
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (supplierRepository.existsByCodeIgnoreCase(code)) {
            throw new DomainException(HttpStatus.CONFLICT, "SUPPLIER_CODE_EXISTS", "Supplier code already exists");
        }
        Instant now = Instant.now();
        Supplier supplier = Supplier.create(
                code, req.nameAr(), req.nameEn(), req.contactName(), req.phone(), req.email(), req.address(), now
        );
        if (!req.active()) {
            supplier.update(req.nameAr(), req.nameEn(), req.contactName(), req.phone(), req.email(), req.address(), false, now);
        }
        return toSupplierResponse(supplierRepository.save(supplier), normalizeLocale(acceptLanguage));
    }

    @Transactional
    public SupplierResponse updateSupplier(UUID id, SaveSupplierRequest req, String acceptLanguage) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "SUPPLIER_NOT_FOUND", "Supplier not found"));
        supplier.update(req.nameAr(), req.nameEn(), req.contactName(), req.phone(), req.email(), req.address(), req.active(), Instant.now());
        return toSupplierResponse(supplierRepository.save(supplier), normalizeLocale(acceptLanguage));
    }

    public List<PurchaseOrderResponse> listPurchaseOrders(String acceptLanguage) {
        String locale = normalizeLocale(acceptLanguage);
        return purchaseOrderRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(po -> toPoResponse(po, locale))
                .toList();
    }

    @Transactional
    public PurchaseOrderResponse createPurchaseOrder(CreatePurchaseOrderRequest req, String acceptLanguage) {
        Supplier supplier = supplierRepository.findById(req.supplierId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "SUPPLIER_NOT_FOUND", "Supplier not found"));
        if (!supplier.isActive()) {
            throw new DomainException(HttpStatus.CONFLICT, "SUPPLIER_INACTIVE", "Cannot create PO for inactive supplier");
        }

        Instant now = Instant.now();
        String actor = AuthenticatedUser.current().map(AuthenticatedUser::username).orElse("admin");
        String poNumber = "PO-" + DATE_FMT.format(now) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);

        PurchaseOrder po = PurchaseOrder.createDraft(poNumber, supplier, req.currencyCode(), req.notes(), actor, now);
        for (CreatePurchaseOrderItemRequest item : req.items()) {
            po.addItem(item.productId(), item.sku(), item.productName(), item.quantity(), item.unitCost());
        }
        return toPoResponse(purchaseOrderRepository.save(po), normalizeLocale(acceptLanguage));
    }

    @Transactional
    public PurchaseOrderResponse updatePurchaseOrderStatus(UUID poId, PurchaseOrderStatus nextStatus, String acceptLanguage) {
        PurchaseOrder po = purchaseOrderRepository.findWithDetailsById(poId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PO_NOT_FOUND", "Purchase order not found"));

        if (!po.getStatus().canTransitionTo(nextStatus)) {
            throw new DomainException(
                    HttpStatus.CONFLICT,
                    "INVALID_PO_TRANSITION",
                    "Cannot transition purchase order from " + po.getStatus() + " to " + nextStatus,
                    Map.of("currentStatus", po.getStatus().name(), "requestedStatus", nextStatus.name())
            );
        }

        Instant now = Instant.now();
        po.transitionTo(nextStatus, now);
        PurchaseOrder saved = purchaseOrderRepository.save(po);

        if (nextStatus == PurchaseOrderStatus.RECEIVED) {
            String actor = AuthenticatedUser.current().map(AuthenticatedUser::username).orElse("admin");
            for (PurchaseOrderItem item : saved.getItems()) {
                inventoryPort.receiveProductStock(item.getProductId(), item.getQuantity(), saved.getPoNumber(), actor);
            }
        }

        return toPoResponse(saved, normalizeLocale(acceptLanguage));
    }

    private static SupplierResponse toSupplierResponse(Supplier s, String locale) {
        return new SupplierResponse(
                s.getId(), s.getCode(), s.resolveName(locale), s.getNameAr(), s.getNameEn(),
                s.getContactName(), s.getPhone(), s.getEmail(), s.getAddress(), s.isActive(), s.getCreatedAt()
        );
    }

    private static PurchaseOrderResponse toPoResponse(PurchaseOrder po, String locale) {
        List<PurchaseOrderItemResponse> itemDtos = po.getItems().stream()
                .map(i -> new PurchaseOrderItemResponse(
                        i.getId(), i.getProductId(), i.getSku(), i.getProductName(),
                        i.getQuantity(), i.getUnitCost(), i.getLineTotal()
                ))
                .toList();
        return new PurchaseOrderResponse(
                po.getId(),
                po.getPoNumber(),
                po.getSupplier().getId(),
                po.getSupplier().resolveName(locale),
                po.getStatus(),
                po.getStatus().allowedTargets().stream().toList(),
                po.getCurrencyCode(),
                po.getTotalCost(),
                po.getNotes(),
                po.getCreatedBy(),
                po.getOrderedAt(),
                po.getReceivedAt(),
                itemDtos,
                po.getCreatedAt()
        );
    }

    private static String normalizeLocale(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) {
            return "ar";
        }
        return acceptLanguage.split(",")[0].trim().toLowerCase(Locale.ROOT).startsWith("en") ? "en" : "ar";
    }
}