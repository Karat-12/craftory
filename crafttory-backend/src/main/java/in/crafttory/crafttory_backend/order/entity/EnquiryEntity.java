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
@Table(name = "enquiries")
public class EnquiryEntity {
    @Id
    private UUID id;
    @Column(name = "reference_code", insertable = false, updatable = false)
    private String referenceCode;
    @Column(name = "idempotency_key")
    private String idempotencyKey;
    @Column(name = "customer_name", nullable = false)
    private String customerName;
    @Column(name = "customer_phone", nullable = false)
    private String customerPhone;
    @Column(name = "customer_email")
    private String customerEmail;
    private String occasion;
    @Column(name = "recipient_name")
    private String recipientName;
    @Column(name = "recipient_phone")
    private String recipientPhone;
    @Column(name = "delivery_address_line1")
    private String deliveryAddressLine1;
    @Column(name = "delivery_address_line2")
    private String deliveryAddressLine2;
    @Column(name = "delivery_city")
    private String deliveryCity;
    @Column(name = "delivery_state")
    private String deliveryState;
    @Column(name = "delivery_postal_code")
    private String deliveryPostalCode;
    @Column(name = "delivery_country_code")
    private String deliveryCountryCode;
    @Column(name = "delivery_address_later", nullable = false)
    private boolean deliveryAddressLater;
    @Column(name = "requested_delivery_date")
    private LocalDate requestedDeliveryDate;
    private BigDecimal budget;
    private String message;
    @Column(name = "currency_code", nullable = false)
    private String currencyCode;
    @Column(name = "known_subtotal")
    private BigDecimal knownSubtotal;
    @Column(name = "estimated_total")
    private BigDecimal estimatedTotal;
    @Column(name = "pricing_requires_quote", nullable = false)
    private boolean pricingRequiresQuote;
    @Column(nullable = false)
    private String status;
    @Column(name = "admin_notes")
    private String adminNotes;
    @Column(name = "customer_facing_notes")
    private String customerFacingNotes;
    @Column(name = "accepted_amount")
    private BigDecimal acceptedAmount;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected EnquiryEntity() {}
    public EnquiryEntity(UUID id, String customerName, String customerPhone, String customerEmail,
            String occasion, String recipientName, String recipientPhone, String addressLine1,
            String addressLine2, String city, String state, String postalCode, String countryCode,
            boolean addressLater, LocalDate requestedDate, BigDecimal budget, String message,
            BigDecimal knownSubtotal, BigDecimal estimatedTotal, boolean pricingRequiresQuote) {
        this.id = id;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.customerEmail = customerEmail;
        this.occasion = occasion;
        this.recipientName = recipientName;
        this.recipientPhone = recipientPhone;
        this.deliveryAddressLine1 = addressLine1;
        this.deliveryAddressLine2 = addressLine2;
        this.deliveryCity = city;
        this.deliveryState = state;
        this.deliveryPostalCode = postalCode;
        this.deliveryCountryCode = countryCode;
        this.deliveryAddressLater = addressLater;
        this.requestedDeliveryDate = requestedDate;
        this.budget = budget;
        this.message = message;
        this.currencyCode = "INR";
        this.knownSubtotal = knownSubtotal;
        this.estimatedTotal = estimatedTotal;
        this.pricingRequiresQuote = pricingRequiresQuote;
        this.status = "NEW";
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }
    public UUID getId() { return id; }
    public String getReferenceCode() { return referenceCode; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getCustomerName() { return customerName; }
    public String getCustomerPhone() { return customerPhone; }
    public String getCustomerEmail() { return customerEmail; }
    public String getOccasion() { return occasion; }
    public String getRecipientName() { return recipientName; }
    public String getRecipientPhone() { return recipientPhone; }
    public String getDeliveryAddressLine1() { return deliveryAddressLine1; }
    public String getDeliveryAddressLine2() { return deliveryAddressLine2; }
    public String getDeliveryCity() { return deliveryCity; }
    public String getDeliveryState() { return deliveryState; }
    public String getDeliveryPostalCode() { return deliveryPostalCode; }
    public String getDeliveryCountryCode() { return deliveryCountryCode; }
    public boolean isDeliveryAddressLater() { return deliveryAddressLater; }
    public LocalDate getRequestedDeliveryDate() { return requestedDeliveryDate; }
    public BigDecimal getBudget() { return budget; }
    public String getMessage() { return message; }
    public BigDecimal getKnownSubtotal() { return knownSubtotal; }
    public BigDecimal getEstimatedTotal() { return estimatedTotal; }
    public boolean isPricingRequiresQuote() { return pricingRequiresQuote; }
    public String getStatus() { return status; }
    public String getAdminNotes() { return adminNotes; }
    public String getCustomerFacingNotes() { return customerFacingNotes; }
    public BigDecimal getAcceptedAmount() { return acceptedAmount; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void updateStatus(String nextStatus) { this.status = nextStatus; this.updatedAt = Instant.now(); }
    public void updateAdminNotes(String notes) { this.adminNotes = notes; this.updatedAt = Instant.now(); }
    public void updateCustomerFacingNotes(String notes) { this.customerFacingNotes = notes; this.updatedAt = Instant.now(); }
    public void setAcceptedAmount(BigDecimal amount) { this.acceptedAmount = amount; this.updatedAt = Instant.now(); }
    public void setIdempotencyKey(String key) { this.idempotencyKey = key; }
}
