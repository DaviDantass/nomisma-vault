package com.davidantasdev.nomismavault.marketdata;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

public interface Benchmarks {

  /** CDI earned by money invested at the start of {@code from} until {@code to}. */
  Optional<Accumulated> cdi(LocalDate from, LocalDate to);

  /** Partial months count in proportion to their days. */
  Optional<Accumulated> ipca(LocalDate from, LocalDate to);

  /**
   * @param ratio 0.1 means 10%
   * @param coveredUntil last day with published data, at most the end of the period
   */
  record Accumulated(BigDecimal ratio, LocalDate coveredUntil) {}
}
