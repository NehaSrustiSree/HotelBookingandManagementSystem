package com.hotel.booking.service;

import com.hotel.booking.model.Role;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.RoleRepository;
import com.hotel.booking.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
@ConditionalOnExpression("'${app.admin.email:}' != ''")
public class AdminBootstrapper implements CommandLineRunner {
    private final UserAccountRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;
    private final String name;

    public AdminBootstrapper(UserAccountRepository users, RoleRepository roles, PasswordEncoder passwordEncoder,
                             @Value("${app.admin.email}") String email,
                             @Value("${app.admin.password}") String password,
                             @Value("${app.admin.name:Aurelia Administrator}") String name) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.password = password;
        this.name = name;
        if (password.length() < 12) {
            throw new IllegalArgumentException("ADMIN_PASSWORD must contain at least 12 characters");
        }
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!users.existsByEmailIgnoreCase(email)) {
            Role adminRole = roles.findByName("ADMIN")
                    .orElseThrow(() -> new IllegalStateException("ADMIN role is missing from database seed data"));
            users.save(new UserAccount(name, email, passwordEncoder.encode(password), null, adminRole));
        }
    }
}
