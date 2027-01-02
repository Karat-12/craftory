package in.crafttory.crafttory_backend.order.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record AdminEnquiryView(UUID id, String referenceCode, String customerName,
        String customerPhone, String customerEmail, String occasion, String recipientName,
        String recipientPhone, DeliveryView delivery, LocalDate requestedDeliveryDate,
        BigDecimal budget, String message, String status, String adminNotes, String currencyCode,
        BigDecimal knownSubtotal, BigDecimal estimatedTotal, boolean pricingRequiresQuote,
        Instant createdAt, Instant updatedAt, List<ItemView> items,
        String customerFacingNotes, BigDecimal acceptedAmount) {
    public record DeliveryView(boolean addressProvidedLater, String line1, String line2,
            String city, String state, String postalCode, String countryCode) {}
    public record ItemView(UUID id, String type, UUID productId, UUID packageId,
            String name, String description, int quantity, BigDecimal unitPrice,
            BigDecimal lineTotal, String customizationDetails, JsonNode variantSnapshot,
            JsonNode personalizationSnapshot, List<ComponentView> components) {}
    public record ComponentView(String type, UUID productId, String name, String description,
            int quantityPerPackage, String customizationDetails, int displayOrder) {}
    public record ListItem(UUID id, String referenceCode, String customerName, String customerPhone,
            String status, Instant createdAt, BigDecimal knownSubtotal, boolean pricingRequiresQuote) {}
}
