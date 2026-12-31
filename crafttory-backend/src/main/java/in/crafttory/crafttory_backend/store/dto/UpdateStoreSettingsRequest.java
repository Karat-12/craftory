package in.crafttory.crafttory_backend.store.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateStoreSettingsRequest(
        @NotBlank @Size(max = 160) String displayName,
        @NotBlank @Email @Size(max = 320) String contactEmail,
        @Size(max = 40) String contactPhone,
        @Size(max = 2048) String instagramUrl,
        @Size(max = 2048) String facebookUrl,
        @Size(max = 2048) String websiteUrl) {}
