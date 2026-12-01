package org.digitalwallet.users.profile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ProfileServiceTest {
    private ProfileRepository repository;
    private ProfileService service;

    @BeforeEach void setUp() { repository = mock(ProfileRepository.class); service = new ProfileService(repository); }

    @Test void profileReadIsScopedToAuthenticatedUserId() {
        var profile = new ProfileDtos.ProfileResponse("p1", "u1", "Ada", "Lovelace", null, "ACTIVE", "now", "now");
        when(repository.findByAuthUserId("u1")).thenReturn(Optional.of(profile));
        assertEquals("u1", service.get("u1").authUserId());
        verify(repository).findByAuthUserId("u1");
    }

    @Test void missingProfileReturnsNotFound() {
        when(repository.findByAuthUserId("missing")).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.get("missing")).getStatusCode().value());
    }

    @Test void updateAuditsSuccessfulChange() {
        var request = new ProfileDtos.UpdateProfileRequest("Ada", "Lovelace", "+254712345678");
        var profile = new ProfileDtos.ProfileResponse("p1", "u1", "Ada", "Lovelace", request.phoneE164(), "ACTIVE", "now", "now");
        when(repository.update("u1", request)).thenReturn(1);
        when(repository.findByAuthUserId("u1")).thenReturn(Optional.of(profile));
        assertEquals(request.phoneE164(), service.update("u1", request).phoneE164());
        verify(repository).audit("u1", "PROFILE_UPDATED", "u1");
    }
}
