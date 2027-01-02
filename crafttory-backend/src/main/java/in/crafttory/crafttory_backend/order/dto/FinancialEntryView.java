package in.crafttory.crafttory_backend.order.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record FinancialEntryView(UUID id, UUID enquiryId, String entryType, String category,
        BigDecimal amount, String currencyCode, LocalDate recordedOn, UUID correctionOf,
        String reason, UUID createdBy, Instant createdAt) {}
