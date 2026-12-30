package com.davidantasdev.nomismavault.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** {@code active} é opcional; sem valor, a situação atual do ativo é mantida. */
public record AssetRequest(
    @NotBlank(message = "Ticker não pode ser vazio")
        @Size(max = 20, message = "Ticker deve ter no máximo 20 caracteres")
        String ticker,
    @NotBlank(message = "Nome do ativo não pode ser vazio")
        @Size(max = 200, message = "Nome deve ter no máximo 200 caracteres")
        String name,
    @NotNull(message = "Categoria não pode ser nula") Long categoryId,
    @PositiveOrZero(message = "Preço não pode ser negativo")
        @Digits(integer = 12, fraction = 8, message = "Preço aceita até 12 inteiros e 8 decimais")
        BigDecimal currentPrice,
    Boolean active) {}
