package in.crafttory.crafttory_backend.product.dto;

import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record ProductView(UUID id, UUID categoryId, String name, String slug,
        String shortDescription, String description, String imageUrl, String imageAlt,
        boolean available, String fulfilmentType, Integer stockQuantity, Integer leadTimeDays,
        boolean featured, JsonNode variants, JsonNode personalizationFields) {}
