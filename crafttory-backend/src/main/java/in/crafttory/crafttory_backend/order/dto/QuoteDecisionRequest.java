package in.crafttory.crafttory_backend.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuoteDecisionRequest(@NotBlank String decision,
        @NotBlank String channel, @Size(max = 1000) String reason) {}
