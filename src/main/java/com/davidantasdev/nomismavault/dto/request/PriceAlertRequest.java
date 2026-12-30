package com.davidantasdev.nomismavault.dto.request;

import com.davidantasdev.nomismavault.entity.enums.AlertCondition;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Criação de alerta pelo usuário autenticado, sem permitir informar outro usuário. */
public record PriceAlertRequest(
    @NotNull(message = "ID do ativo não pode ser nulo") Long assetId,
    @NotNull(message = "Preço alvo não pode ser nulo")
        @DecimalMin(value = "0.01", message = "Preço alvo deve ser maior que 0")
        BigDecimal targetPrice,
    @NotNull(message = "Condição não pode ser nula") AlertCondition condition) {}
