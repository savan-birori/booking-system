package org.digitalwallet.notifications;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Validated
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationRepository repository;
    private final String serviceToken;
    public NotificationController(NotificationRepository repository,
            @Value("${security.internal-service-token:}") String serviceToken) {
        this.repository = repository; this.serviceToken = serviceToken;
    }

    @GetMapping
    public java.util.List<NotificationDtos.NotificationResponse> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue="50") @Min(1) @Max(100) int limit,
            @RequestParam(defaultValue="0") @Min(0) int offset) {
        return repository.list(jwt.getSubject(), limit, offset);
    }

    @PatchMapping("/{id}/read")
    public NotificationDtos.NotificationResponse markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return repository.markRead(id, jwt.getSubject()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
    }

    @PostMapping("/internal") @ResponseStatus(HttpStatus.CREATED)
    public void create(@RequestHeader(value="X-Service-Token", required=false) String token,
            @Valid @RequestBody NotificationDtos.CreateRequest request) {
        requireInternal(token); repository.create(request);
    }

    private void requireInternal(String supplied) {
        if (serviceToken.isBlank() || supplied == null || !MessageDigest.isEqual(serviceToken.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid service credential");
    }
}
