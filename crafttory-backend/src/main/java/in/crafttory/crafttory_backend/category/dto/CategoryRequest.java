package in.crafttory.crafttory_backend.category.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Size(max = 180) String slug,
        @Size(max = 10000) String description,
        boolean active,
        @NotNull @Min(0) Integer displayOrder) {}
