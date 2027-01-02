package in.crafttory.crafttory_backend.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "order_outbox")
public class OrderOutboxEntity {
    @Id private UUID id;
    @Column(name = "enquiry_id", nullable = false) private UUID enquiryId;
    @Column(name = "event_type", nullable = false) private String eventType;
    @Column(name = "idempotency_key", nullable = false) private String idempotencyKey;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private JsonNode payload;
    @Column(nullable = false) private String status;
    @Column(nullable = false) private int attempts;
    @Column(name = "next_attempt_at", nullable = false) private Instant nextAttemptAt;
    @Column(name = "provider_message_id") private String providerMessageId;
    @Column(name = "failure_reason") private String failureReason;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected OrderOutboxEntity() {}
    public OrderOutboxEntity(UUID id, UUID enquiryId, String eventType, String idempotencyKey, JsonNode payload) {
        this.id = id;
        this.enquiryId = enquiryId;
        this.eventType = eventType;
        this.idempotencyKey = idempotencyKey;
        this.payload = payload;
        this.status = "PENDING";
        this.nextAttemptAt = Instant.now();
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }
    public void claim() { this.status = "SENDING"; this.updatedAt = Instant.now(); }
    public void sent(String providerMessageId) {
        this.status = "SENT"; this.providerMessageId = providerMessageId;
        this.failureReason = null; this.updatedAt = Instant.now();
    }
    public void failed(int attempts, Instant nextAttemptAt, String reason, boolean terminal) {
        this.attempts = attempts; this.nextAttemptAt = nextAttemptAt;
        this.failureReason = reason; this.status = terminal ? "FAILED" : "PENDING";
        this.updatedAt = Instant.now();
    }
    public void retry() {
        this.status = "PENDING"; this.attempts = 0; this.nextAttemptAt = Instant.now();
        this.failureReason = null; this.updatedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getEnquiryId() { return enquiryId; }
    public String getEventType() { return eventType; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public JsonNode getPayload() { return payload; }
    public String getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public String getProviderMessageId() { return providerMessageId; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
