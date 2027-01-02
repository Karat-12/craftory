package in.crafttory.crafttory_backend.order.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record FinancialEntryRequest(
        @NotBlank @Pattern(regexp = "(?i)COLLECTION|EXPENSE") String entryType,
        @Pattern(regexp = "(?i)PRODUCT|WRAPPING|DELIVERY|ADDITIONAL|OTHER") String category,
        @NotNull @Digits(integer = 10, fraction = 2)
        @DecimalMin(value = "-9999999999.99") @DecimalMax("9999999999.99") BigDecimal amount,
        @NotNull LocalDate recordedOn, UUID correctionOf, @NotBlank @Size(max = 1000) String reason) {}
