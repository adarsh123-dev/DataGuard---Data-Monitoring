
package com.dataguard.service.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dataguard.dto.auth.AuthResponse;
import com.dataguard.dto.auth.LoginRequest;
import com.dataguard.dto.auth.RegisterRequest;
import com.dataguard.dto.user.UserResponse;
import com.dataguard.entity.Role;
import com.dataguard.entity.User;
import com.dataguard.exception.DuplicateResourceException;
import com.dataguard.repository.UserRepository;
import com.dataguard.security.CustomUserDetailsService;
import com.dataguard.security.JwtService;
import com.dataguard.service.audit.AuditLogService;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;
    private final long tokenExpiration;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            CustomUserDetailsService userDetailsService,
            JwtService jwtService,
            AuditLogService auditLogService,
            @Value("${app.jwt.expiration}") long tokenExpiration) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
        this.tokenExpiration = tokenExpiration;
    }

    // Register new user
    public AuthResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(
                request.email().trim().toLowerCase())) {

            throw new DuplicateResourceException(
                    "An account with this email already exists"
            );
        }

        User user = new User();

        user.setName(request.name().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(request.password()));

        // Public registration always assigns USER role
        user.setRole(Role.USER);
        user.setEnabled(true);

        User savedUser = userRepository.save(user);

        auditLogService.logActivity(
                savedUser.getEmail(),
                "USER_REGISTERED",
                "New user registered: " + savedUser.getName(),
                "USER",
                savedUser.getId(),
                null
        );

        UserDetails userDetails =
                userDetailsService.loadUserByUsername(savedUser.getEmail());

        String token = jwtService.generateToken(userDetails);

        return createAuthResponse(token, savedUser);
    }

    // Login existing user
    public AuthResponse login(LoginRequest request) {

        String email = request.email().trim().toLowerCase();

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        request.password()
                )
        );

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Authenticated user not found"
                        )
                );

        UserDetails userDetails =
                userDetailsService.loadUserByUsername(email);

        String token = jwtService.generateToken(userDetails);

        auditLogService.logActivity(
                email,
                "USER_LOGIN_SUCCESS",
                "User logged in successfully",
                "USER",
                user.getId(),
                null
        );

        return createAuthResponse(token, user);
    }

    // Get logged-in user's profile
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalStateException("User not found")
                );

        return mapToUserResponse(user);
    }

    // Create authentication response
    private AuthResponse createAuthResponse(
            String token,
            User user) {

        return new AuthResponse(
                token,
                "Bearer",
                tokenExpiration / 1000,
                mapToUserResponse(user)
        );
    }

    // Convert User entity into UserResponse DTO
    private UserResponse mapToUserResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled()
        );
    }
}
