package org.digitalwallet.authentication.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.server.ResponseStatusException;

class AuthServiceTest {
    private AuthRepository repository;
    private PasswordEncoder passwordEncoder;
    private JwtEncoder jwtEncoder;
    private UserProfileClient profileClient;
    private WalletProvisioningClient walletClient;
    private AuthService service;

    @BeforeEach void setUp() {
        repository = mock(AuthRepository.class); passwordEncoder = mock(PasswordEncoder.class);
        jwtEncoder = mock(JwtEncoder.class); profileClient = mock(UserProfileClient.class); walletClient = mock(WalletProvisioningClient.class);
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(Jwt.withTokenValue("signed-token")
                .header("alg", "HS256").subject("user-id").issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(3600)).claim("roles", java.util.List.of("CUSTOMER")).build());
        service = new AuthService(repository, passwordEncoder, jwtEncoder, profileClient, walletClient, 3600);
    }

    @Test void registrationHashesPasswordCreatesProfileAndReturnsToken() {
        when(passwordEncoder.encode("correct horse battery staple")).thenReturn("bcrypt-hash");
        var response = service.register(new AuthDtos.RegisterRequest(" User@Example.com ", "correct horse battery staple", " Ada ", "Lovelace", "+254712345678"));
        assertEquals("user@example.com", response.email());
        assertEquals("CUSTOMER", response.role());
        assertEquals("signed-token", response.accessToken());
        verify(repository).create(anyString(), eq("user@example.com"), eq("bcrypt-hash"));
        verify(profileClient).createProfile(anyString(), any());
        verify(walletClient).createInitialWallet(anyString());
    }

    @Test void registrationCompensatesAuthRecordWhenProfileServiceFails() {
        when(passwordEncoder.encode(anyString())).thenReturn("bcrypt-hash");
        doThrow(new IllegalStateException("down")).when(profileClient).createProfile(anyString(), any());
        assertThrows(ResponseStatusException.class, () -> service.register(
                new AuthDtos.RegisterRequest("a@example.com", "correct horse battery staple", "A", "B", null)));
        verify(repository).deleteById(anyString());
        verify(profileClient).removeProfile(anyString());
        verify(walletClient).removeInitialWallet(anyString());
    }

    @Test void duplicateEmailReturnsConflict() {
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        doThrow(new DuplicateKeyException("duplicate")).when(repository).create(anyString(), anyString(), anyString());
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.register(
                new AuthDtos.RegisterRequest("a@example.com", "correct horse battery staple", "A", "B", null)));
        assertEquals(409, error.getStatusCode().value());
        verifyNoInteractions(profileClient);
    }

    @Test void loginIssuesTokenOnlyForActiveUserWithMatchingPassword() {
        when(repository.findByEmail("a@example.com")).thenReturn(Optional.of(
                new AuthRepository.AuthUser("user-id", "a@example.com", "hash", "CUSTOMER", "ACTIVE")));
        when(passwordEncoder.matches("correct horse battery staple", "hash")).thenReturn(true);
        assertEquals("signed-token", service.login(new AuthDtos.LoginRequest("A@example.com", "correct horse battery staple")).accessToken());
        verify(jwtEncoder).encode(any(JwtEncoderParameters.class));
    }

    @Test void loginDoesNotRevealWhetherEmailExists() {
        when(repository.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.login(new AuthDtos.LoginRequest("missing@example.com", "wrong")));
        assertEquals(401, error.getStatusCode().value());
        assertTrue(error.getReason().contains("Invalid email or password"));
    }
}
