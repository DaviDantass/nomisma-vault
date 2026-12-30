package com.davidantasdev.nomismavault.portfolio.internal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;

public record IncomeRequest(
    @NotNull(message = "Ativo é obrigatório") Long assetId,
    @NotNull(message = "Tipo é obrigatório") IncomeType type,
    @NotNull(message = "Valor bruto é obrigatório")
        @Positive(message = "Valor bruto deve ser maior que 0")
        @Digits(integer = 18, fraction = 2, message = "Valor bruto aceita até 2 casas decimais")
        BigDecimal grossAmount,
    @PositiveOrZero(message = "Imposto não pode ser negativo")
        @Digits(integer = 18, fraction = 2, message = "Imposto aceita até 2 casas decimais")
        BigDecimal taxWithheld,
    @NotNull(message = "Data de pagamento é obrigatória") LocalDate paymentDate) {}
