package com.ecommerce.identity.application;

import com.ecommerce.identity.domain.entity.AppUser;
import com.ecommerce.identity.infrastructure.persistence.AppUserRepository;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedsecurity.CurrentUserPasswordVerifier;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IdentityPasswordVerifierService implements CurrentUserPasswordVerifier {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public IdentityPasswordVerifierService(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public void verifyCurrentUserPassword(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_PASSWORD", "Current password confirmation is required");
        }
        AuthenticatedUser current = AuthenticatedUser.current()
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"));
        AppUser user = userRepository.findById(current.userId())
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "User not found"));
        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_PASSWORD", "Current password is incorrect");
        }
    }
}