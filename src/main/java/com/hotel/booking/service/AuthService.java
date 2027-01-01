package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.AuthResponse;
import com.hotel.booking.dto.ApiDtos.LoginRequest;
import com.hotel.booking.dto.ApiDtos.RegisterRequest;
import com.hotel.booking.model.Role;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.RoleRepository;
import com.hotel.booking.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {
    private final UserAccountRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;
    private final UserService userService;
    private final long tokenMinutes;
    private final long rememberMeTokenMinutes;

    public AuthService(UserAccountRepository users, RoleRepository roles, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtEncoder jwtEncoder, UserService userService,
                       @Value("${app.jwt.expiration-minutes:60}") long tokenMinutes,
                       @Value("${app.jwt.remember-me-expiration-minutes:10080}") long rememberMeTokenMinutes) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
        this.userService = userService;
        this.tokenMinutes = tokenMinutes;
        this.rememberMeTokenMinutes = rememberMeTokenMinutes;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        Role customerRole = roles.findByName("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("CUSTOMER role is missing from database seed data"));
        UserAccount user = users.save(new UserAccount(request.fullName().trim(), email,
                passwordEncoder.encode(request.password()), blankToNull(request.phone()), customerRole));
        return issueToken(user, tokenMinutes);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(Locale.ROOT), request.password()));
        UserAccount user = users.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated account could not be loaded"));
        return issueToken(user, request.rememberMe() ? rememberMeTokenMinutes : tokenMinutes);
    }

    private AuthResponse issueToken(UserAccount user, long validityMinutes) {
        Instant now = Instant.now();
        Instant expires = now.plusSeconds(validityMinutes * 60);
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                org.springframework.security.oauth2.jwt.JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder()
                        .issuer("hotel-booking-system")
                        .subject(user.getEmail())
                        .issuedAt(now)
                        .expiresAt(expires)
                        .claim("roles", user.getRoles().stream().map(Role::getName).toList())
                        .claim("userId", user.getId())
                        .build())).getTokenValue();
        return new AuthResponse(token, "Bearer", expires, userService.response(user));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
