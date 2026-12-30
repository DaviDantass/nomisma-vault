package com.davidantasdev.nomismavault.identity.internal;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The current password is required only to change the e-mail or password. */
public record ProfileUpdateRequest(
    @NotBlank(message = "Nome não pode ser vazio")
        @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres")
        String name,
    @NotBlank(message = "Email não pode ser vazio")
        @Email(message = "Email inválido")
        @Size(max = 100, message = "Email deve ter no máximo 100 caracteres")
        String email,
    @Size(min = 6, max = 72, message = "Senha deve ter entre 6 e 72 caracteres") String newPassword,
    String currentPassword) {}
