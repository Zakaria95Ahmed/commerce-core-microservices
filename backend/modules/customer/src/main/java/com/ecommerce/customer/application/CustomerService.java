package com.ecommerce.customer.application;

import com.ecommerce.customer.domain.entity.CustomerAddress;
import com.ecommerce.customer.domain.entity.CustomerProfile;
import com.ecommerce.customer.infrastructure.persistence.CustomerProfileRepository;
import com.ecommerce.customer.web.dto.CustomerDtos.CustomerAddressResponse;
import com.ecommerce.customer.web.dto.CustomerDtos.CustomerProfileResponse;
import com.ecommerce.customer.web.dto.CustomerDtos.SaveAddressRequest;
import com.ecommerce.customer.web.dto.CustomerDtos.UpdateCustomerProfileRequest;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CustomerService {

    private final CustomerProfileRepository repository;

    public CustomerService(CustomerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public CustomerProfileResponse getOrCreateCurrentProfile(AuthenticatedUser user) {
        CustomerProfile profile = repository.findWithAddressesByUserId(user.userId())
                .orElseGet(() -> repository.save(CustomerProfile.create(
                        user.userId(),
                        user.username(),
                        user.username() + "@store.eg",
                        null,
                        user.preferredLocale(),
                        Instant.now()
                )));
        return toResponse(profile);
    }

    @Transactional
    public CustomerProfileResponse updateProfile(AuthenticatedUser user, UpdateCustomerProfileRequest req) {
        Instant now = Instant.now();
        CustomerProfile profile = repository.findWithAddressesByUserId(user.userId())
                .orElseGet(() -> CustomerProfile.create(
                        user.userId(), req.fullName(), req.email(), req.phone(), req.preferredLocale(), now
                ));
        profile.update(req.fullName(), req.email(), req.phone(), req.preferredLocale(), now);
        return toResponse(repository.save(profile));
    }

    @Transactional
    public CustomerProfileResponse addAddress(AuthenticatedUser user, SaveAddressRequest req) {
        Instant now = Instant.now();
        CustomerProfile profile = repository.findWithAddressesByUserId(user.userId())
                .orElseGet(() -> CustomerProfile.create(
                        user.userId(), user.username(), user.username() + "@store.eg", null, user.preferredLocale(), now
                ));
        profile.addAddress(
                req.label(), req.recipientName(), req.phone(), req.city(),
                req.streetAddress(), req.notes(), req.defaultAddress(), now
        );
        return toResponse(repository.save(profile));
    }

    @Transactional
    public CustomerProfileResponse setDefaultAddress(AuthenticatedUser user, UUID addressId) {
        CustomerProfile profile = repository.findWithAddressesByUserId(user.userId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Customer profile not found"));
        profile.markDefaultAddress(addressId, Instant.now());
        return toResponse(repository.save(profile));
    }

    @Transactional
    public CustomerProfileResponse deleteAddress(AuthenticatedUser user, UUID addressId) {
        CustomerProfile profile = repository.findWithAddressesByUserId(user.userId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Customer profile not found"));
        if (!profile.removeAddress(addressId, Instant.now())) {
            throw new DomainException(HttpStatus.NOT_FOUND, "ADDRESS_NOT_FOUND", "Address not found");
        }
        return toResponse(repository.save(profile));
    }

    public List<CustomerProfileResponse> listAllProfiles() {
        return repository.findAllByOrderByCreatedAtDesc().stream()
                .map(CustomerService::toResponse)
                .toList();
    }

    private static CustomerProfileResponse toResponse(CustomerProfile p) {
        List<CustomerAddressResponse> addresses = p.getAddresses().stream()
                .sorted(Comparator.comparing(CustomerAddress::isDefaultAddress).reversed()
                        .thenComparing(CustomerAddress::getCreatedAt))
                .map(a -> new CustomerAddressResponse(
                        a.getId(), a.getLabel(), a.getRecipientName(), a.getPhone(),
                        a.getCity(), a.getStreetAddress(), a.getNotes(), a.isDefaultAddress()
                ))
                .toList();
        return new CustomerProfileResponse(
                p.getId(), p.getUserId(), p.getFullName(), p.getEmail(), p.getPhone(),
                p.getPreferredLocale(), addresses, p.getUpdatedAt()
        );
    }
}