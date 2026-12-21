package com.payflow.auth;

import com.payflow.auth.dto.AuthResponse;
import com.payflow.auth.dto.CreateHrAccountRequest;
import com.payflow.auth.dto.LoginRequest;
import com.payflow.auth.dto.RegisterRequest;
import com.payflow.user.Role;
import com.payflow.user.RoleName;
import com.payflow.user.RoleRepository;
import com.payflow.user.User;
import com.payflow.user.UserRepository;
import com.payflow.user.dto.UserResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                       JwtService jwtService, JwtProperties jwtProperties) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        ensurePasswordSupported(request.password());
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateAccountException();
        }
        User user = new User(email, passwordEncoder.encode(request.password()), request.fullName().trim());
        user.addRole(getRole(RoleName.EMPLOYEE));
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse createHrAccount(CreateHrAccountRequest request) {
        ensurePasswordSupported(request.password());
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateAccountException();
        }
        User user = new User(email, passwordEncoder.encode(request.password()), request.fullName().trim());
        user.addRole(getRole(RoleName.HR));
        return toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        ensurePasswordSupported(request.password());
        String email = normalizeEmail(request.email());
        final Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (AuthenticationException exception) {
            throw new InvalidCredentialsException();
        }
        UserDetails principal = (UserDetails) authentication.getPrincipal();
        User user = userRepository.findByEmailIgnoreCase(email).orElseThrow(InvalidCredentialsException::new);
        return new AuthResponse(jwtService.generateToken(principal), "Bearer",
                jwtProperties.getExpirationMs() / 1000, toResponse(user));
    }

    private Role getRole(RoleName roleName) {
        return roleRepository.findByName(roleName)
                .orElseThrow(() -> new AuthenticationServiceException("Required role is not initialized"));
    }

    private void ensurePasswordSupported(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new PasswordPolicyException();
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private UserResponse toResponse(User user) {
        Set<RoleName> roles = user.getRoles().stream().map(Role::getName).collect(Collectors.toUnmodifiableSet());
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.isEnabled(), roles, user.getCreatedAt());
    }
}
