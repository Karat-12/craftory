package in.crafttory.crafttory_backend.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StatusRequest(@NotBlank @Size(max = 32) String status) {}
