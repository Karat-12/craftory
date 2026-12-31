package in.crafttory.crafttory_backend.store.dto;

import java.time.Instant;
import java.util.UUID;

public record AdminStoreSettingsView(UUID id, String displayName, String contactEmail, String contactPhone,
        String instagramUrl, String facebookUrl, String websiteUrl, UUID updatedBy, Instant updatedAt) {}
