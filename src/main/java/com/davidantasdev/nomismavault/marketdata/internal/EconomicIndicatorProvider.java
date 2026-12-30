package com.davidantasdev.nomismavault.marketdata.internal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface EconomicIndicatorProvider {

  EconomicObservation getLatest(String seriesCode);

  /** Oldest first; empty when nothing was published in the period. */
  List<EconomicObservation> getBetween(String seriesCode, LocalDate from, LocalDate to);

  record EconomicObservation(BigDecimal value, LocalDate referenceDate) {}
}
