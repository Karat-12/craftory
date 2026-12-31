package in.crafttory.crafttory_backend.product.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductView(UUID id, UUID categoryId, String name, String slug,
        String shortDescription, String description, String pricingMode, BigDecimal price,
        String currencyCode, String imageUrl, String imageAlt, boolean available) {}
