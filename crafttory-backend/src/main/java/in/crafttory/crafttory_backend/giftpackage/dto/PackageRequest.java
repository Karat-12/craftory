package in.crafttory.crafttory_backend.giftpackage.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PackageRequest(
        @Deprecated UUID categoryId,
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
        boolean featured,
        @jakarta.validation.constraints.Size(max = 100) List<@jakarta.validation.constraints.NotNull @Valid ComponentRequest> components,
        @Size(max = 80) String tier,
        @Size(max = 255) String imagePublicId,
        tools.jackson.databind.JsonNode imageMetadata,
        @Size(max = 2048) String featuredImageUrl) {
    public PackageRequest(UUID categoryId, String name, String slug, String shortDescription,
            String description, String pricingMode, BigDecimal price, String imageUrl, String imageAlt,
            boolean available, boolean active, boolean featured, List<ComponentRequest> components) {
        this(categoryId, name, slug, shortDescription, description, pricingMode, price, imageUrl,
                imageAlt, available, active, featured, components, null, null, null, null);
    }
    public record ComponentRequest(
            @NotBlank @Pattern(regexp = "(?i)PRODUCT|CUSTOM") String type,
            UUID productId,
            @Size(max = 200) String name,
            @Size(max = 10000) String description,
            @Size(max = 10000) String customizationDetails,
            @jakarta.validation.constraints.NotNull @Positive Integer quantity,
            @jakarta.validation.constraints.NotNull @Min(0) Integer displayOrder,
            boolean optional) {
        public ComponentRequest(String type, UUID productId, String name, String description,
                String customizationDetails, Integer quantity, Integer displayOrder) {
            this(type, productId, name, description, customizationDetails, quantity, displayOrder, false);
        }
    }
}
