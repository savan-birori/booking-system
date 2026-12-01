package org.digitalwallet.users.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class ProfileDtos {
    private ProfileDtos() {}
    public record CreateProfileRequest(@NotBlank String authUserId, @NotBlank @Size(max=80) String firstName,
            @NotBlank @Size(max=80) String lastName, @Pattern(regexp="^$|^\\+[1-9]\\d{7,14}$") String phoneE164) {}
    public record UpdateProfileRequest(@NotBlank @Size(max=80) String firstName,
            @NotBlank @Size(max=80) String lastName, @Pattern(regexp="^$|^\\+[1-9]\\d{7,14}$") String phoneE164) {}
    public record ProfileResponse(String id, String authUserId, String firstName, String lastName,
            String phoneE164, String status, String createdAt, String updatedAt) {}
}
