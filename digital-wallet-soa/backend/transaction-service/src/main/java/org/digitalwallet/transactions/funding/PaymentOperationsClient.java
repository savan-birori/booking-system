package org.digitalwallet.transactions.funding;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PaymentOperationsClient {
    private final RestClient client;
    private final String serviceToken;
    public PaymentOperationsClient(RestClient.Builder builder,
            @Value("${services.payment.base-url:http://localhost:8085}") String baseUrl,
            @Value("${security.internal-service-token:}") String serviceToken) {
        this.client = builder.baseUrl(baseUrl).build(); this.serviceToken = serviceToken;
    }
    public FundingDtos.PaymentResponse simulate(String transactionId, String direction, String method, long amount) {
        return client.post().uri("/internal/payments/simulate").header("X-Service-Token", serviceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new FundingDtos.PaymentSimulationRequest(transactionId, direction, method, amount, "KES"))
                .retrieve().body(FundingDtos.PaymentResponse.class);
    }
    public void reverse(String transactionId) {
        client.post().uri("/internal/payments/{transactionId}/reverse", transactionId)
                .header("X-Service-Token", serviceToken).retrieve().toBodilessEntity();
    }
}
