package in.crafttory.crafttory_backend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;

public record LoginRequest(@NotBlank @Email @Size(max = 320) String email,
        @NotBlank @Size(max = 72) String password) {}
