package com.ecommerce.customer.web;

import com.ecommerce.customer.application.CustomerService;
import com.ecommerce.customer.web.dto.CustomerDtos.CustomerProfileResponse;
import com.ecommerce.customer.web.dto.CustomerDtos.SaveAddressRequest;
import com.ecommerce.customer.web.dto.CustomerDtos.UpdateCustomerProfileRequest;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/api/v1/customer/profile")
    public CustomerProfileResponse getMyProfile() {
        return customerService.getOrCreateCurrentProfile(requireUser());
    }

    @PutMapping("/api/v1/customer/profile")
    public CustomerProfileResponse updateMyProfile(@Valid @RequestBody UpdateCustomerProfileRequest request) {
        return customerService.updateProfile(requireUser(), request);
    }

    @PostMapping("/api/v1/customer/addresses")
    public ResponseEntity<CustomerProfileResponse> addAddress(@Valid @RequestBody SaveAddressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.addAddress(requireUser(), request));
    }

    @PatchMapping("/api/v1/customer/addresses/{id}/default")
    public CustomerProfileResponse setDefaultAddress(@PathVariable("id") UUID id) {
        return customerService.setDefaultAddress(requireUser(), id);
    }

    @DeleteMapping("/api/v1/customer/addresses/{id}")
    public CustomerProfileResponse deleteAddress(@PathVariable("id") UUID id) {
        return customerService.deleteAddress(requireUser(), id);
    }

    @GetMapping("/api/v1/admin/customers")
    @PreAuthorize("hasAuthority('order:read')")
    public List<CustomerProfileResponse> listAdminCustomers() {
        return customerService.listAllProfiles();
    }

    private static AuthenticatedUser requireUser() {
        return AuthenticatedUser.current()
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"));
    }
}