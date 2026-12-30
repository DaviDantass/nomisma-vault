package com.davidantasdev.nomismavault.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** {@code active} é opcional; sem valor, a situação atual do ativo é mantida. */
public record AssetRequest(
    @NotBlank(message = "Ticker não pode ser vazio") String ticker,
    @NotBlank(message = "Nome do ativo não pode ser vazio") String name,
    @NotNull(message = "Categoria não pode ser nula") Long categoryId,
    @DecimalMin(value = "0", message = "Preço não pode ser negativo") BigDecimal currentPrice,
    Boolean active) {}
