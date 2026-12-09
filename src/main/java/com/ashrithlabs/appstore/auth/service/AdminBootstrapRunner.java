package com.ashrithlabs.appstore.auth.service;

import com.ashrithlabs.appstore.auth.entity.AdminRole;
import com.ashrithlabs.appstore.auth.entity.AdminUser;
import com.ashrithlabs.appstore.auth.repository.AdminUserRepository;
import com.ashrithlabs.appstore.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public AdminBootstrapRunner(
            AdminUserRepository adminUserRepository,
            PasswordEncoder passwordEncoder,
            AppProperties appProperties
    ) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!appProperties.getAdmin().isSeedEnabled()) {
            return;
        }
        if (adminUserRepository.count() > 0) {
            return;
        }
        String email = appProperties.getAdmin().getEmail();
        String password = appProperties.getAdmin().getPassword();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.warn("No admin users exist and ADMIN_EMAIL/ADMIN_PASSWORD are not set; skipping initial admin bootstrap.");
            return;
        }

        AdminUser admin = new AdminUser();
        admin.setEmail(email.trim().toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setDisplayName(appProperties.getAdmin().getDisplayName());
        admin.setRole(AdminRole.SUPER_ADMIN);
        admin.setEnabled(true);
        adminUserRepository.save(admin);

        log.info("Seeded initial administrator account: {}", admin.getEmail());
    }
}
