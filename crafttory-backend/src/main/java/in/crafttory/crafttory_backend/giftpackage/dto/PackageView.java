package in.crafttory.crafttory_backend.giftpackage.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PackageView(UUID id, UUID categoryId, String name, String slug,
        String shortDescription, String description, String pricingMode, BigDecimal price,
        String currencyCode, String imageUrl, String imageAlt, boolean available,
        boolean featured, List<ComponentView> components) {
    public record ComponentView(String type, UUID productId, String name, String description,
            int quantityPerPackage, String customizationDetails, int displayOrder) {}
}
