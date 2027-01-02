package in.crafttory.crafttory_backend.order.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record QuoteView(UUID id, int revisionNumber, BigDecimal amount, String currencyCode,
        String customerFacingNotes, String decision, String decisionChannel, String decisionReason,
        UUID createdBy, Instant createdAt, Instant sentAt, Instant decidedAt) {}
