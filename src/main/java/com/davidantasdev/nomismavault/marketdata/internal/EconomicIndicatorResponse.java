package com.davidantasdev.nomismavault.marketdata.internal;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EconomicIndicatorResponse(
    String indicator, String seriesCode, String name, BigDecimal value, LocalDate referenceDate) {}
