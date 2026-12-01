package org.digitalwallet.notifications;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class NotificationDtos {
    private NotificationDtos() {}
    public record CreateRequest(@NotBlank @Size(max=120) String eventKey,
            @NotBlank String recipientUserId, @NotBlank @Size(max=40) String notificationType,
            @NotBlank @Size(max=120) String title, @NotBlank @Size(max=500) String body,
            @Size(max=40) String transactionReference) {}
    public record NotificationResponse(String id, String type, String title, String body,
            String transactionReference, boolean read, String createdAt, String readAt) {}
}
