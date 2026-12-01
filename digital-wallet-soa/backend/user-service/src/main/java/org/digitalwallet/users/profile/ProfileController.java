package org.digitalwallet.users.profile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class ProfileController {
    private final ProfileService service;
    private final String internalToken;
    public ProfileController(ProfileService service, @Value("${security.internal-service-token:}") String internalToken) {
        this.service = service; this.internalToken = internalToken;
    }
    @GetMapping("/me") public ProfileDtos.ProfileResponse me(@AuthenticationPrincipal Jwt jwt) { return service.get(jwt.getSubject()); }
    @PutMapping("/me") public ProfileDtos.ProfileResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProfileDtos.UpdateProfileRequest request) {
        return service.update(jwt.getSubject(), request);
    }
    @PostMapping("/internal/profiles") @ResponseStatus(HttpStatus.CREATED)
    public ProfileDtos.ProfileResponse create(@RequestHeader(value="X-Service-Token", required=false) String token,
            @Valid @RequestBody ProfileDtos.CreateProfileRequest request) {
        requireInternalToken(token); return service.create(request);
    }
    @DeleteMapping("/internal/profiles/{authUserId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void compensate(@RequestHeader(value="X-Service-Token", required=false) String token, @PathVariable String authUserId) {
        requireInternalToken(token); service.removeForRegistrationCompensation(authUserId);
    }
    private void requireInternalToken(String supplied) {
        if (internalToken.isBlank() || supplied == null || !MessageDigest.isEqual(
                internalToken.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8)))
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid service credential");
    }
}
