package org.digitalwallet.users.profile;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProfileService {
    private final ProfileRepository repository;
    public ProfileService(ProfileRepository repository) { this.repository = repository; }
    public ProfileDtos.ProfileResponse create(ProfileDtos.CreateProfileRequest request) {
        repository.create(UUID.randomUUID().toString(), request);
        repository.audit(request.authUserId(), "PROFILE_CREATED", request.authUserId());
        return get(request.authUserId());
    }
    public ProfileDtos.ProfileResponse get(String authUserId) {
        return repository.findByAuthUserId(authUserId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile not found"));
    }
    public ProfileDtos.ProfileResponse update(String authUserId, ProfileDtos.UpdateProfileRequest request) {
        if (repository.update(authUserId, request) == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile not found");
        repository.audit(authUserId, "PROFILE_UPDATED", authUserId);
        return get(authUserId);
    }
    public void removeForRegistrationCompensation(String authUserId) { repository.delete(authUserId); }
}
