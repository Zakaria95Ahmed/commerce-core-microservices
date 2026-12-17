package com.ecommerce.identity.bootstrap;

import com.ecommerce.identity.domain.entity.AppUser;
import com.ecommerce.identity.domain.entity.Role;
import com.ecommerce.identity.infrastructure.persistence.AppUserRepository;
import com.ecommerce.identity.infrastructure.persistence.RoleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@Profile("dev")
public class DevIdentitySeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevIdentitySeeder.class);

    private final AppUserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public DevIdentitySeeder(
            AppUserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUserIfAbsent("superadmin", "admin@store.eg", "المدير العام", "Admin@12345", "SUPER_ADMIN");
        seedUserIfAbsent("customer", "customer@store.eg", "عميل تجريبي", "Customer@12345", "CUSTOMER");
    }

    private void seedUserIfAbsent(
            String username,
            String email,
            String fullName,
            String rawPassword,
            String roleCode
    ) {
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            return;
        }
        Role role = roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new IllegalStateException("Required role missing from DB: " + roleCode));

        AppUser user = AppUser.create(
                username,
                email,
                fullName,
                passwordEncoder.encode(rawPassword),
                "ar",
                Instant.now()
        );
        user.assignRole(role);
        userRepository.save(user);
        log.info("Seeded dev user '{}' with role '{}'", username, roleCode);
    }
}