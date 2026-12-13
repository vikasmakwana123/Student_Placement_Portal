package com.team9.studentplacementportalbackend.auth.config;

import com.team9.studentplacementportalbackend.auth.dao.AdminProfile;
import com.team9.studentplacementportalbackend.auth.dao.AdminProfileRepository;
import com.team9.studentplacementportalbackend.auth.dao.Role;
import com.team9.studentplacementportalbackend.auth.dao.UserAccount;
import com.team9.studentplacementportalbackend.auth.dao.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminBootstrapRunner implements ApplicationRunner {
    private final String email;
    private final String password;
    private final String name;
    private final UserAccountRepository users;
    private final AdminProfileRepository admins;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapRunner(
            @Value("${app.bootstrap-admin.email:}") String email,
            @Value("${app.bootstrap-admin.password:}") String password,
            @Value("${app.bootstrap-admin.name:Platform Administrator}") String name,
            UserAccountRepository users,
            AdminProfileRepository admins,
            PasswordEncoder passwordEncoder) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.users = users;
        this.admins = admins;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isBlank()) {
            return;
        }
        if (email.isBlank() || email.length() > 255 || password.length() < 12 || password.length() > 72
                || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalStateException(
                    "Bootstrap admin requires a valid email and a password of at least 12 characters");
        }
        String normalizedEmail = email.trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(normalizedEmail)) {
            if (users.findByEmailIgnoreCase(normalizedEmail).filter(user -> user.getRole() == Role.ADMIN)
                    .filter(user -> admins.findByUserId(user.getUserId()).isPresent()).isPresent()) {
                return;
            }
            throw new IllegalStateException("Bootstrap admin email is already used by another account");
        }
        UserAccount user = users.saveAndFlush(new UserAccount(
                normalizedEmail, passwordEncoder.encode(password), Role.ADMIN));
        admins.save(new AdminProfile(user.getUserId(), name));
    }
}
