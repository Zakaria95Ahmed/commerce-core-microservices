package com.ecommerce.customer.application;

import com.ecommerce.customer.domain.entity.CustomerProfile;
import com.ecommerce.customer.infrastructure.persistence.CustomerProfileRepository;
import com.ecommerce.customer.web.CrmAdminController;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomerIdorAndRbacTest {

    @Test
    void customerCannotDeleteAnotherCustomersAddressIdor() {
        CustomerProfileRepository repo = mock(CustomerProfileRepository.class);
        CustomerService service = new CustomerService(repo);

        UUID userAId = UUID.randomUUID();
        UUID userBId = UUID.randomUUID();
        Instant now = Instant.now();

        CustomerProfile profileA = CustomerProfile.create(userAId, "User A", "a@store.eg", "0100", "ar", now);
        CustomerProfile profileB = CustomerProfile.create(userBId, "User B", "b@store.eg", "0111", "ar", now);
        UUID addressBelongingToB = profileB.addAddress("Home", "User B", "0111", "Cairo", "Street 1", null, true, now).getId();

        when(repo.findWithAddressesByUserId(userAId)).thenReturn(Optional.of(profileA));
        AuthenticatedUser userA = new AuthenticatedUser(userAId, "userA", "ar", Set.of("CUSTOMER"), Set.of("customer:self"));

        assertThatThrownBy(() -> service.deleteAddress(userA, addressBelongingToB))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Address not found");
        assertThat(profileB.getAddresses()).hasSize(1);
    }

    @Test
    void crmAdminControllerRequiresGranularCrmPermissions() {
        for (Method m : CrmAdminController.class.getDeclaredMethods()) {
            PreAuthorize pre = m.getAnnotation(PreAuthorize.class);
            if (pre == null) continue;
            if (m.getName().startsWith("get")) {
                assertThat(pre.value()).isEqualTo("hasAuthority('crm:read')");
            } else {
                assertThat(pre.value()).isEqualTo("hasAuthority('crm:manage')");
            }
        }
    }
}