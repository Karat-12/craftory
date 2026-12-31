package in.crafttory.crafttory_backend.auth.dto;

import java.time.Instant;
import java.util.UUID;

public record LoginResponse(String accessToken, String tokenType, Instant expiresAt, AdminView admin) {
    public record AdminView(UUID id, String name, String email, String role) {}
}
