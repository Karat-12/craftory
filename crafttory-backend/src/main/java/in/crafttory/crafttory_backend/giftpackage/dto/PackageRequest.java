package in.crafttory.crafttory_backend.giftpackage.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PackageRequest(
        @NotNull UUID categoryId,
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 220) String slug,
        @Size(max = 500) String shortDescription,
        @Size(max = 10000) String description,
        @NotBlank @Pattern(regexp = "(?i)FIXED|QUOTE_ONLY") String pricingMode,
        @Digits(integer = 10, fraction = 2) @DecimalMin("0.00") BigDecimal price,
        @Size(max = 2048) String imageUrl,
        @Size(max = 500) String imageAlt,
        boolean available,
        boolean active,
        boolean featured,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid ComponentRequest> components) {
    public record ComponentRequest(
            @NotBlank @Pattern(regexp = "(?i)PRODUCT|CUSTOM") String type,
            UUID productId,
            @Size(max = 200) String name,
            @Size(max = 10000) String description,
            @Size(max = 10000) String customizationDetails,
            @NotNull @Positive Integer quantity,
            @NotNull @Min(0) Integer displayOrder) {}
}
