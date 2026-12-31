package in.crafttory.crafttory_backend.giftpackage.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AdminPackageView(UUID id, UUID categoryId, String categoryName, String name, String slug,
        String shortDescription, String description, String pricingMode, BigDecimal price,
        String currencyCode, String imageUrl, String imageAlt, boolean available, boolean active,
        boolean featured, boolean eligibleForEnquiry, List<ComponentView> components) {
    public record ComponentView(UUID id, String type, UUID productId, String name, String description,
            String customizationDetails, int quantity, int displayOrder) {}
}
