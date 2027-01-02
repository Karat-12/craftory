package in.crafttory.crafttory_backend.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record ProductRequest(
        @NotNull UUID categoryId,
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 220) String slug,
        @Size(max = 500) String shortDescription,
        @Size(max = 10000) String description,
        @Pattern(regexp = "(?i)FIXED|QUOTE_ONLY") String pricingMode,
        @Digits(integer = 10, fraction = 2) @DecimalMin("0.00") BigDecimal price,
        @Size(max = 2048) String imageUrl,
        @Size(max = 500) String imageAlt,
        boolean available,
        boolean active,
        @Size(max = 100) String sku,
        @Pattern(regexp = "(?i)READY_STOCK|MADE_TO_ORDER|SUPPLIER_BASED") String fulfilmentType,
        @jakarta.validation.constraints.PositiveOrZero Integer stockQuantity,
        @jakarta.validation.constraints.PositiveOrZero Integer leadTimeDays,
        boolean featured,
        JsonNode variants,
        JsonNode personalizationFields,
        @Size(max = 255) String imagePublicId,
        JsonNode imageMetadata) {}
