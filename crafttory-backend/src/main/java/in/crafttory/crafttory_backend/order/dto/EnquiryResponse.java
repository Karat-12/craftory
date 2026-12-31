package in.crafttory.crafttory_backend.order.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record EnquiryResponse(String referenceCode, String status, String message,
        String currencyCode, Pricing pricing, List<ItemView> items) {
    public record Pricing(BigDecimal knownSubtotal, boolean knownSubtotalIsEstimate,
            BigDecimal estimatedTotal, boolean requiresQuote) {}
    public record ItemView(String type, String name, int quantity, BigDecimal unitPrice,
            BigDecimal lineTotal, List<ComponentView> components) {}
    public record ComponentView(String type, UUID productId, String name, String description,
            int quantityPerPackage, String customizationDetails) {}
}
