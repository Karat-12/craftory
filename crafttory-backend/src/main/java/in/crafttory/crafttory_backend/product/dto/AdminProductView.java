package in.crafttory.crafttory_backend.product.dto;

import java.math.BigDecimal;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record AdminProductView(UUID id, UUID categoryId, String categoryName, String name, String slug,
        String shortDescription, String description, String pricingMode, BigDecimal price,
        String currencyCode, String imageUrl, String imageAlt, boolean available, boolean active,
        String sku, String fulfilmentType, Integer stockQuantity, Integer leadTimeDays, boolean featured,
        JsonNode variants, JsonNode personalizationFields, String imagePublicId, JsonNode imageMetadata) {}
