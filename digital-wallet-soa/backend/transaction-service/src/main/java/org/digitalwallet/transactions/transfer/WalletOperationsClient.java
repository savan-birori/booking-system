package org.digitalwallet.transactions.transfer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class WalletOperationsClient {
    private final RestClient client;
    private final String serviceToken;
    public WalletOperationsClient(RestClient.Builder builder,
            @Value("${services.wallet.base-url:http://localhost:8083}") String baseUrl,
            @Value("${security.internal-service-token:}") String serviceToken) {
        this.client = builder.baseUrl(baseUrl).build(); this.serviceToken = serviceToken;
    }
    public TransferDtos.InternalWallet getWallet(String id) {
        return client.get().uri("/api/wallets/internal/{id}", id).header("X-Service-Token", serviceToken)
                .retrieve().body(TransferDtos.InternalWallet.class);
    }
    public TransferDtos.WalletOperationResponse apply(String id, String operationKey, String operationType, long amountMinor) {
        return client.post().uri("/api/wallets/internal/{id}/operations", id).header("X-Service-Token", serviceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new TransferDtos.WalletOperationRequest(operationKey, operationType, amountMinor))
                .retrieve().body(TransferDtos.WalletOperationResponse.class);
    }
}
