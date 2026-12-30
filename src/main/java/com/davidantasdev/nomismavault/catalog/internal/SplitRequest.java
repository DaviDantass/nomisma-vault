package com.davidantasdev.nomismavault.catalog.internal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

public record SplitRequest(
    @NotNull(message = "Data é obrigatória") LocalDate effectiveDate,
    @Positive(message = "Quantidade antiga deve ser maior que 0") int oldShares,
    @Positive(message = "Quantidade nova deve ser maior que 0") int newShares) {}
