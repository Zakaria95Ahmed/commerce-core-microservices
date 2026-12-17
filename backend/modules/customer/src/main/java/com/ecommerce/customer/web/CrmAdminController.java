package com.ecommerce.customer.web;

import com.ecommerce.customer.application.CrmService;
import com.ecommerce.customer.web.dto.CrmDtos.CreateInteractionRequest;
import com.ecommerce.customer.web.dto.CrmDtos.CreateTaskRequest;
import com.ecommerce.customer.web.dto.CrmDtos.CrmCustomer360Response;
import com.ecommerce.customer.web.dto.CrmDtos.CrmCustomerSummaryResponse;
import com.ecommerce.customer.web.dto.CrmDtos.CrmInteractionResponse;
import com.ecommerce.customer.web.dto.CrmDtos.CrmOverviewResponse;
import com.ecommerce.customer.web.dto.CrmDtos.CrmTaskResponse;
import com.ecommerce.customer.web.dto.CrmDtos.UpdateTaskStatusRequest;
import com.ecommerce.customer.web.dto.CrmDtos.UpsertCrmContactRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/crm")
public class CrmAdminController {

    private final CrmService crmService;

    public CrmAdminController(CrmService crmService) {
        this.crmService = crmService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('crm:read')")
    public CrmOverviewResponse getOverview() {
        return crmService.getOverview();
    }

    @GetMapping("/customers/detail")
    @PreAuthorize("hasAuthority('crm:read')")
    public CrmCustomer360Response getCustomer360(@RequestParam("email") String email) {
        return crmService.getCustomer360(email);
    }

    @PostMapping("/contacts")
    @PreAuthorize("hasAuthority('crm:manage')")
    public ResponseEntity<CrmCustomerSummaryResponse> createContact(@Valid @RequestBody UpsertCrmContactRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(crmService.upsertContact(request));
    }

    @PutMapping("/contacts")
    @PreAuthorize("hasAuthority('crm:manage')")
    public CrmCustomerSummaryResponse updateContact(@Valid @RequestBody UpsertCrmContactRequest request) {
        return crmService.upsertContact(request);
    }

    @PostMapping("/interactions")
    @PreAuthorize("hasAuthority('crm:manage')")
    public ResponseEntity<CrmInteractionResponse> addInteraction(@Valid @RequestBody CreateInteractionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(crmService.addInteraction(request));
    }

    @DeleteMapping("/interactions/{id}")
    @PreAuthorize("hasAuthority('crm:manage')")
    public ResponseEntity<Void> deleteInteraction(@PathVariable("id") UUID id) {
        crmService.deleteInteraction(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/tasks")
    @PreAuthorize("hasAuthority('crm:manage')")
    public ResponseEntity<CrmTaskResponse> createTask(@Valid @RequestBody CreateTaskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(crmService.createTask(request));
    }

    @PatchMapping("/tasks/{id}/status")
    @PreAuthorize("hasAuthority('crm:manage')")
    public CrmTaskResponse updateTaskStatus(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateTaskStatusRequest request
    ) {
        return crmService.updateTaskStatus(id, request.status());
    }

    @DeleteMapping("/tasks/{id}")
    @PreAuthorize("hasAuthority('crm:manage')")
    public ResponseEntity<Void> deleteTask(@PathVariable("id") UUID id) {
        crmService.deleteTask(id);
        return ResponseEntity.noContent().build();
    }
}