package org.digitalwallet.transactions.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NotificationOperationsClient {
    private static final Logger log = LoggerFactory.getLogger(NotificationOperationsClient.class);
    private final RestClient client;
    private final String serviceToken;
    public NotificationOperationsClient(RestClient.Builder builder,
            @Value("${services.notification.base-url:http://localhost:8087}") String baseUrl,
            @Value("${security.internal-service-token:}") String serviceToken) {
        this.client = builder.baseUrl(baseUrl).build(); this.serviceToken = serviceToken;
    }

    public void notify(String eventKey, String userId, String type, String title, String body, String reference) {
        try {
            client.post().uri("/api/notifications/internal").header("X-Service-Token", serviceToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new CreateNotificationRequest(eventKey, userId, type, title, body, reference))
                    .retrieve().toBodilessEntity();
        } catch (RuntimeException ex) {
            log.warn("Could not deliver in-app notification for transaction {}: {}", reference, ex.getMessage());
        }
    }

    private record CreateNotificationRequest(String eventKey, String recipientUserId, String notificationType,
            String title, String body, String transactionReference) {}
}
