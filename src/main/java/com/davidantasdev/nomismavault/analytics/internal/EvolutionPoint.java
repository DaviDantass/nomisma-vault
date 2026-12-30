package com.davidantasdev.nomismavault.analytics.internal;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EvolutionPoint(
    LocalDate date, BigDecimal totalInvested, BigDecimal currentValue, BigDecimal profitLoss) {}
