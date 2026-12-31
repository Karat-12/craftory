package in.crafttory.crafttory_backend.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record EnquiryRequest(
        @NotNull @Valid Customer customer,
        @Size(max = 160) String occasion,
        @Valid Recipient recipient,
        @NotNull @Valid Delivery delivery,
        @Valid Budget budget,
        @Size(max = 10000) String message,
        @NotEmpty @Size(max = 50) List<@NotNull @Valid Item> items) {
    public record Customer(@NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 40) String phone,
            @Email @Size(max = 320) String email) {}
    public record Recipient(@Size(max = 200) String name, @Size(max = 40) String phone) {}
    public record Delivery(LocalDate requestedDate, boolean addressProvidedLater,
            @Valid Address address) {}
    public record Address(@Size(max = 300) String line1, @Size(max = 300) String line2,
            @Size(max = 160) String city, @Size(max = 160) String state,
            @Size(max = 32) String postalCode, @Size(max = 2) String countryCode) {}
    public record Budget(@NotNull @Digits(integer = 10, fraction = 2) @DecimalMin("0.00") BigDecimal amount,
            @NotBlank String currencyCode) {}
    public record Item(@NotBlank String type, UUID productId, UUID packageId,
            @Size(max = 200) String name, @Size(max = 10000) String description,
            @NotNull @Positive Integer quantity, @Size(max = 10000) String customizationDetails) {}

}
