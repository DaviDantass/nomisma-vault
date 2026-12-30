package com.davidantasdev.nomismavault.identity.internal;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthenticationRequest(
    @NotBlank(message = "Email is required")
        @Email(message = "Invalid email")
        @Size(max = 100, message = "Email must not exceed 100 characters")
        String email,
    @NotBlank(message = "Password is required") String password) {}
