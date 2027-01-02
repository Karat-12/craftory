package in.crafttory.crafttory_backend.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "financial_entries")
public class FinancialEntryEntity {
    @Id private UUID id;
    @Column(name = "enquiry_id", nullable = false) private UUID enquiryId;
    @Column(name = "entry_type", nullable = false) private String entryType;
    private String category;
    @Column(nullable = false) private BigDecimal amount;
    @Column(name = "currency_code", nullable = false) private String currencyCode;
    @Column(name = "recorded_on", nullable = false) private LocalDate recordedOn;
    @Column(name = "correction_of") private UUID correctionOf;
    @Column(nullable = false) private String reason;
    @Column(name = "created_by") private UUID createdBy;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected FinancialEntryEntity() {}
    public FinancialEntryEntity(UUID id, UUID enquiryId, String entryType, String category,
            BigDecimal amount, LocalDate recordedOn, UUID correctionOf, String reason, UUID createdBy) {
        this.id = id;
        this.enquiryId = enquiryId;
        this.entryType = entryType;
        this.category = category;
        this.amount = amount;
        this.currencyCode = "INR";
        this.recordedOn = recordedOn;
        this.correctionOf = correctionOf;
        this.reason = reason;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getEnquiryId() { return enquiryId; }
    public String getEntryType() { return entryType; }
    public String getCategory() { return category; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrencyCode() { return currencyCode; }
    public LocalDate getRecordedOn() { return recordedOn; }
    public UUID getCorrectionOf() { return correctionOf; }
    public String getReason() { return reason; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
