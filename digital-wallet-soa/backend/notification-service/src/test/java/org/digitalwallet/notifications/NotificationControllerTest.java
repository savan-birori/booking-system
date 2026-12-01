package org.digitalwallet.notifications;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationControllerTest {
    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final NotificationController controller = new NotificationController(repository, "internal-token-for-tests-32-bytes");

    @Test void internalEventIsStoredWithServiceCredential() {
        var request = new NotificationDtos.CreateRequest("event-1", "user-1", "DEPOSIT", "Deposit completed", "KES 10.00 credited", "TXN-1");
        controller.create("internal-token-for-tests-32-bytes", request);
        verify(repository).create(request);
    }

    @Test void internalCreateRejectsInvalidServiceCredential() {
        var request = new NotificationDtos.CreateRequest("event-1", "user-1", "DEPOSIT", "Deposit completed", "KES 10.00 credited", "TXN-1");
        assertEquals(403, assertThrows(ResponseStatusException.class, () -> controller.create("wrong", request)).getStatusCode().value());
        verifyNoInteractions(repository);
    }

    @Test void customerQueriesAreScopedToJwtSubject() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("customer-1").build();
        when(repository.list("customer-1", 25, 5)).thenReturn(List.of());
        assertTrue(controller.list(jwt, 25, 5).isEmpty());
        verify(repository).list("customer-1", 25, 5);
    }

    @Test void markReadOnlyReturnsNotificationsOwnedByCustomer() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("customer-1").build();
        var notification = new NotificationDtos.NotificationResponse("n-1", "DEPOSIT", "Deposit", "Credited", "TXN-1", true, "now", "now");
        when(repository.markRead("n-1", "customer-1")).thenReturn(Optional.of(notification));
        assertSame(notification, controller.markRead(jwt, "n-1"));
    }
}
