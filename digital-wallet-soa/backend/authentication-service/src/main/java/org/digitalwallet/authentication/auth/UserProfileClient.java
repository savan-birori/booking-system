package org.digitalwallet.authentication.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class UserProfileClient {
    private final RestClient client;
    private final String serviceToken;

    public UserProfileClient(RestClient.Builder builder,
            @Value("${services.user.base-url:http://localhost:8082}") String baseUrl,
            @Value("${security.internal-service-token:}") String serviceToken) {
        this.client = builder.baseUrl(baseUrl).build();
        this.serviceToken = serviceToken;
    }

    public void createProfile(String userId, AuthDtos.RegisterRequest request) {
        client.post().uri("/api/users/internal/profiles").header("X-Service-Token", serviceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateProfileRequest(userId, request.firstName().trim(), request.lastName().trim(), request.phoneE164()))
                .retrieve().toBodilessEntity();
    }

    public void removeProfile(String userId) {
        client.delete().uri("/api/users/internal/profiles/{id}", userId).header("X-Service-Token", serviceToken)
                .retrieve().toBodilessEntity();
    }

    private record CreateProfileRequest(String authUserId, String firstName, String lastName, String phoneE164) {}
}
