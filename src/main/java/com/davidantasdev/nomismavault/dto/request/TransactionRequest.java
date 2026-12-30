package com.davidantasdev.nomismavault.dto.request;

import com.davidantasdev.nomismavault.entity.enums.TransactionType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionRequest(
    @NotNull(message = "ID do ativo não pode ser nulo") Long assetId,
    @NotNull(message = "Tipo de transação não pode ser nulo") TransactionType type,
    @NotNull(message = "Quantidade não pode ser nula")
        @Positive(message = "Quantidade deve ser maior que 0")
        @Digits(
            integer = 12,
            fraction = 8,
            message = "Quantidade aceita até 12 inteiros e 8 decimais")
        BigDecimal quantity,
    @NotNull(message = "Preço não pode ser nulo")
        @Positive(message = "Preço deve ser maior que 0")
        @Digits(integer = 12, fraction = 8, message = "Preço aceita até 12 inteiros e 8 decimais")
        BigDecimal price,
    @NotNull(message = "Data da transação não pode ser nula") LocalDate transactionDate,
    @PositiveOrZero(message = "Taxa não pode ser negativa")
        @Digits(integer = 8, fraction = 2, message = "Taxa aceita até 2 decimais")
        BigDecimal fees,
    String notes) {}
