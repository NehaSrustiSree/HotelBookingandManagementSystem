package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.LoginRequest;
import com.hotel.booking.model.Role;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.RoleRepository;
import com.hotel.booking.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock private UserAccountRepository users;
    @Mock private RoleRepository roles;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtEncoder jwtEncoder;
    @Mock private UserService userService;
    @Mock private UserAccount user;
    @Mock private Role role;

    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, roles, passwordEncoder, authenticationManager, jwtEncoder, userService, 60, 10080);
        when(authenticationManager.authenticate(any()))
                .thenReturn(new UsernamePasswordAuthenticationToken("guest@example.com", null, List.of()));
        when(users.findByEmailIgnoreCase("guest@example.com")).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("guest@example.com");
        when(user.getRoles()).thenReturn(Set.of(role));
        when(role.getName()).thenReturn("CUSTOMER");
        when(jwtEncoder.encode(any())).thenReturn(Jwt.withTokenValue("signed-token")
                .header("alg", "HS256")
                .subject("guest@example.com")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build());
    }

    @Test
    void rememberMeIssuesLongerLivedJwt() {
        service.login(new LoginRequest("guest@example.com", "password", false));
        ArgumentCaptor<JwtEncoderParameters> regularParameters = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(regularParameters.capture());
        Instant regularExpiry = regularParameters.getValue().getClaims().getExpiresAt();

        clearInvocations(jwtEncoder);
        service.login(new LoginRequest("guest@example.com", "password", true));
        ArgumentCaptor<JwtEncoderParameters> rememberedParameters = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(rememberedParameters.capture());

        Instant rememberedExpiry = rememberedParameters.getValue().getClaims().getExpiresAt();
        assertTrue(Duration.between(regularExpiry, rememberedExpiry).toDays() >= 6);
    }
}
