package in.crafttory.crafttory_backend.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "quote_revisions")
public class QuoteRevisionEntity {
    @Id private UUID id;
    @Column(name = "enquiry_id", nullable = false) private UUID enquiryId;
    @Column(name = "revision_number", nullable = false) private int revisionNumber;
    @Column(nullable = false) private BigDecimal amount;
    @Column(name = "currency_code", nullable = false) private String currencyCode;
    @Column(name = "customer_facing_notes") private String customerFacingNotes;
    @Column(nullable = false) private String decision;
    @Column(name = "decision_channel") private String decisionChannel;
    @Column(name = "decision_reason") private String decisionReason;
    @Column(name = "created_by") private UUID createdBy;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "sent_at") private Instant sentAt;
    @Column(name = "decided_at") private Instant decidedAt;

    protected QuoteRevisionEntity() {}
    public QuoteRevisionEntity(UUID id, UUID enquiryId, int revisionNumber, BigDecimal amount,
            String notes, UUID createdBy) {
        this.id = id;
        this.enquiryId = enquiryId;
        this.revisionNumber = revisionNumber;
        this.amount = amount;
        this.currencyCode = "INR";
        this.customerFacingNotes = notes;
        this.decision = "PREPARED";
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
    }
    public void markSent() { this.decision = "SENT"; this.sentAt = Instant.now(); }
    public void supersede() { this.decision = "SUPERSEDED"; }
    public void decide(String decision, String channel, String reason) {
        this.decision = decision;
        this.decisionChannel = channel;
        this.decisionReason = reason;
        this.decidedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getEnquiryId() { return enquiryId; }
    public int getRevisionNumber() { return revisionNumber; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrencyCode() { return currencyCode; }
    public String getCustomerFacingNotes() { return customerFacingNotes; }
    public String getDecision() { return decision; }
    public String getDecisionChannel() { return decisionChannel; }
    public String getDecisionReason() { return decisionReason; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSentAt() { return sentAt; }
    public Instant getDecidedAt() { return decidedAt; }
}
