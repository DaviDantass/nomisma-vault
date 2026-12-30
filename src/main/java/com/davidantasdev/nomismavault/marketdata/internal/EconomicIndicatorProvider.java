package com.davidantasdev.nomismavault.marketdata.internal;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface EconomicIndicatorProvider {

  EconomicObservation getLatest(String seriesCode);

  record EconomicObservation(BigDecimal value, LocalDate referenceDate) {}
}
