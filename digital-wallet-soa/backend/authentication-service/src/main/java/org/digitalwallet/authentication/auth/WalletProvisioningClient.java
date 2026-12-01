package org.digitalwallet.authentication.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class WalletProvisioningClient {
    private final RestClient client;
    private final String serviceToken;
    public WalletProvisioningClient(RestClient.Builder builder,
            @Value("${services.wallet.base-url:http://localhost:8083}") String baseUrl,
            @Value("${security.internal-service-token:}") String serviceToken) {
        this.client = builder.baseUrl(baseUrl).build(); this.serviceToken = serviceToken;
    }
    public void createInitialWallet(String ownerId) {
        client.post().uri("/api/wallets/internal/initial").header("X-Service-Token", serviceToken)
                .contentType(MediaType.APPLICATION_JSON).body(new InitialWalletRequest(ownerId)).retrieve().toBodilessEntity();
    }
    public void removeInitialWallet(String ownerId) {
        client.delete().uri("/api/wallets/internal/initial/{ownerId}", ownerId).header("X-Service-Token", serviceToken)
                .retrieve().toBodilessEntity();
    }
    private record InitialWalletRequest(String ownerUserId) {}
}
