package com.davidantasdev.nomismavault.dto.request;

import com.davidantasdev.nomismavault.entity.enums.AlertCondition;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/** Criação de alerta pelo usuário autenticado, sem permitir informar outro usuário. */
public record PriceAlertRequest(
    @NotNull(message = "ID do ativo não pode ser nulo") Long assetId,
    @NotNull(message = "Preço alvo não pode ser nulo")
        @Positive(message = "Preço alvo deve ser maior que 0")
        @Digits(
            integer = 12,
            fraction = 8,
            message = "Preço alvo aceita até 12 inteiros e 8 decimais")
        BigDecimal targetPrice,
    @NotNull(message = "Condição não pode ser nula") AlertCondition condition) {}
