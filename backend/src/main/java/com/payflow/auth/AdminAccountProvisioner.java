package com.payflow.auth;

import com.payflow.user.Role;
import com.payflow.user.RoleName;
import com.payflow.user.RoleRepository;
import com.payflow.user.User;
import com.payflow.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Component
public class AdminAccountProvisioner implements ApplicationRunner {
    private static final String ADMIN_EMAIL = "admin@payflow.com";
    private static final String DEFAULT_ADMIN_FULL_NAME = "PayFlow Administrator";

    private final boolean enabled;
    private final String fullName;
    private final String password;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminAccountProvisioner(
            @Value("${app.admin.provisioning.enabled:false}") boolean enabled,
            @Value("${app.admin.provisioning.full-name:}") String fullName,
            @Value("${app.admin.provisioning.password:}") String password,
            UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.enabled = enabled;
        this.fullName = fullName;
        this.password = password;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) return;
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("Admin provisioning is enabled but the password is missing");
        }
        if (password.codePointCount(0, password.length()) < 12) {
            throw new IllegalStateException("Admin provisioning password must be at least 12 characters");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Admin provisioning password exceeds BCrypt's 72-byte limit");
        }

        Optional<User> existingAccount = userRepository.findByEmailIgnoreCase(ADMIN_EMAIL);
        if (existingAccount.isPresent()) {
            User admin = existingAccount.get();
            boolean isAdmin = admin.getRoles().stream().anyMatch(existingRole -> existingRole.getName() == RoleName.ADMIN);
            boolean hasNonAdminRole = admin.getRoles().stream().anyMatch(existingRole -> existingRole.getName() != RoleName.ADMIN);
            if (!isAdmin || hasNonAdminRole) {
                throw new IllegalStateException("The configured Admin email belongs to a non-Admin account; provisioning refused");
            }
            admin.setPasswordHash(passwordEncoder.encode(password));
            userRepository.saveAndFlush(admin);
            return;
        }

        Role role = roleRepository.findByName(RoleName.ADMIN)
                .orElseThrow(() -> new AuthenticationServiceException("Required role is not initialized"));
        String adminFullName = fullName == null || fullName.isBlank()
                ? DEFAULT_ADMIN_FULL_NAME
                : fullName.trim();
        User admin = new User(ADMIN_EMAIL, passwordEncoder.encode(password), adminFullName);
        admin.addRole(role);
        userRepository.saveAndFlush(admin);
    }
}
