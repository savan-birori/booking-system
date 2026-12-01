package org.digitalwallet.authentication.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}
    public record RegisterRequest(@Email @NotBlank @Size(max=254) String email,
                                  @NotBlank @Size(min=12,max=72) String password,
                                  @NotBlank @Size(max=80) String firstName,
                                  @NotBlank @Size(max=80) String lastName,
                                  @Size(max=20) String phoneE164) {}
    public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}
    public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds, String userId, String email, String role) {}
}
