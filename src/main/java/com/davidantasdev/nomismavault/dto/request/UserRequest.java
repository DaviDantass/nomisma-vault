package com.davidantasdev.nomismavault.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRequest(
    @NotBlank(message = "Nome não pode ser vazio") String name,
    @NotBlank(message = "Email não pode ser vazio") @Email(message = "Email inválido") String email,
    @NotBlank(message = "Senha não pode ser vazia")
        @Size(min = 6, max = 72, message = "Senha deve ter entre 6 e 72 caracteres")
        String password) {}
