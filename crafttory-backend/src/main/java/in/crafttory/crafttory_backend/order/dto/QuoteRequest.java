package in.crafttory.crafttory_backend.order.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record QuoteRequest(@NotNull @Digits(integer = 10, fraction = 2)
        @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount,
        @Size(max = 10000) String customerFacingNotes) {}
