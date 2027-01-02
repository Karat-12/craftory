package in.crafttory.crafttory_backend.order.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationOutboxView(UUID id, UUID enquiryId, String eventType,
        String status, int attempts, String providerMessageId, String failureReason,
        Instant nextAttemptAt, Instant createdAt) {}
