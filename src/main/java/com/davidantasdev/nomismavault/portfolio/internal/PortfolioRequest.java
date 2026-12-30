package com.davidantasdev.nomismavault.portfolio.internal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PortfolioRequest(
    @NotBlank(message = "Nome do portfólio não pode ser vazio")
        @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres")
        String name,
    String description) {}
