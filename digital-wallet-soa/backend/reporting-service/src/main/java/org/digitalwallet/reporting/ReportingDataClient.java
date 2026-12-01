package org.digitalwallet.reporting;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ReportingDataClient {
    private final RestClient walletClient;
    private final RestClient transactionClient;
    public ReportingDataClient(RestClient.Builder builder,
            @Value("${services.wallet.base-url:http://localhost:8083}") String walletUrl,
            @Value("${services.transaction.base-url:http://localhost:8086}") String transactionUrl) {
        this.walletClient = builder.clone().baseUrl(walletUrl).build();
        this.transactionClient = builder.clone().baseUrl(transactionUrl).build();
    }

    public List<ReportDtos.Wallet> wallets(String jwt) {
        List<ReportDtos.Wallet> result = walletClient.get().uri("/api/wallets")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt).retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<>() {});
        return result == null ? List.of() : result;
    }

    public List<ReportDtos.Transaction> transactions(String jwt) {
        List<ReportDtos.Transaction> result = new ArrayList<>();
        for (int offset = 0; offset < 5000; offset += 100) {
            int pageOffset = offset;
            List<ReportDtos.Transaction> page = transactionClient.get()
                    .uri(uri -> uri.path("/api/transactions").queryParam("limit", 100).queryParam("offset", pageOffset).build())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt).retrieve()
                    .body(new org.springframework.core.ParameterizedTypeReference<>() {});
            if (page == null || page.isEmpty()) break;
            result.addAll(page);
            if (page.size() < 100) break;
        }
        return result;
    }

    public ReportDtos.AdminOverview adminOverview(String jwt) {
        return transactionClient.get().uri("/api/transactions/admin/overview")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt).retrieve()
                .body(ReportDtos.AdminOverview.class);
    }
}
