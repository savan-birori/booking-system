package org.digitalwallet.authentication.auth;

import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final AuthRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final UserProfileClient profileClient;
    private final WalletProvisioningClient walletClient;
    private final long tokenTtl;

    public AuthService(AuthRepository repository, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
            UserProfileClient profileClient, WalletProvisioningClient walletClient, @Value("${security.jwt.ttl-seconds:3600}") long tokenTtl) {
        this.repository = repository; this.passwordEncoder = passwordEncoder; this.jwtEncoder = jwtEncoder;
        this.profileClient = profileClient; this.walletClient = walletClient; this.tokenTtl = tokenTtl;
    }

    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 UTF-8 bytes");
        String id = UUID.randomUUID().toString();
        String email = normalizeEmail(request.email());
        try { repository.create(id, email, passwordEncoder.encode(request.password())); }
        catch (DuplicateKeyException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered"); }
        try {
            profileClient.createProfile(id, request);
            walletClient.createInitialWallet(id);
        } catch (RuntimeException ex) {
            try { walletClient.removeInitialWallet(id); } catch (RuntimeException compensationFailure) { ex.addSuppressed(compensationFailure); }
            try { profileClient.removeProfile(id); } catch (RuntimeException compensationFailure) { ex.addSuppressed(compensationFailure); }
            repository.deleteById(id);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not create customer profile; registration was rolled back", ex);
        }
        return issue(id, email, "CUSTOMER");
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        String email = normalizeEmail(request.email());
        AuthRepository.AuthUser user = repository.findByEmail(email)
                .filter(row -> "ACTIVE".equals(row.status()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.passwordHash()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        return issue(user.id(), user.email(), user.role());
    }

    private AuthDtos.AuthResponse issue(String userId, String email, String role) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("digital-wallet-auth").subject(userId)
                .issuedAt(now).expiresAt(now.plusSeconds(tokenTtl)).claim("email", email)
                .claim("roles", List.of(role)).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new AuthDtos.AuthResponse(token, "Bearer", tokenTtl, userId, email, role);
    }

    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
}
