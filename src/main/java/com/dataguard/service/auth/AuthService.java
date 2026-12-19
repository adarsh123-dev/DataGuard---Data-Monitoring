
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
import com.dataguard.exception.ResourceNotFoundException;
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

    // Register a new user
    public AuthResponse register(RegisterRequest request) {

        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException(
                    "An account with this email already exists"
            );
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));

        // Public registration always assigns USER role
        user.setRole(Role.USER);
        user.setEnabled(true);

        User savedUser = userRepository.save(user);

        // Record registration activity
        auditLogService.logActivity(
                savedUser.getEmail(),
                "USER_REGISTERED",
                "New user registered: " + savedUser.getName(),
                "USER",
                savedUser.getId(),
                null
        );

        UserDetails userDetails =
                userDetailsService.loadUserByUsername(email);

        String token = jwtService.generateToken(userDetails);

        return createAuthResponse(token, savedUser);
    }

    // Login an existing user
    public AuthResponse login(LoginRequest request) {

        String email = request.email().trim().toLowerCase();

        // Authenticate user credentials
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        request.password()
                )
        );

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User account not found"
                        )
                );

        // Generate JWT token
        UserDetails userDetails =
                userDetailsService.loadUserByUsername(email);

        String token = jwtService.generateToken(userDetails);

        // Record successful login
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

    // Get the logged-in user's profile
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User account not found"
                        )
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
