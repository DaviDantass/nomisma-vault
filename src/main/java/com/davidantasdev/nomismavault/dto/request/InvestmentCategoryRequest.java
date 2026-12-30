package com.davidantasdev.nomismavault.dto.request;

import com.davidantasdev.nomismavault.entity.enums.RiskLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InvestmentCategoryRequest(
    @NotBlank(message = "Nome da categoria não pode ser vazio")
        @Size(max = 50, message = "Nome deve ter no máximo 50 caracteres")
        String name,
    String description,
    @NotNull(message = "Nível de risco não pode ser nulo") RiskLevel riskLevel) {}
