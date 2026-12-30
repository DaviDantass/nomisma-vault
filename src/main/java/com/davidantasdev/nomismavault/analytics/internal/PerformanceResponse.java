package com.davidantasdev.nomismavault.analytics.internal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;

/**
 * @param timeWeightedReturnPercent null when nothing was invested in the period
 * @param annualReturnPercent null when it cannot be calculated; the reason is in {@code
 *     annualReturnUnavailableReason}
 * @param estimatedAssets assets valued without a recent market price
 * @param cdi null when the period is not covered
 * @param ipca null when the period is not covered
 * @param realReturnPercent time-weighted return above inflation, up to {@code ipca.coveredUntil}
 */
public record PerformanceResponse(
    LocalDate from,
    LocalDate to,
    BigDecimal startValue,
    BigDecimal endValue,
    BigDecimal invested,
    BigDecimal received,
    BigDecimal gain,
    BigDecimal timeWeightedReturnPercent,
    BigDecimal annualReturnPercent,
    String annualReturnUnavailableReason,
    Collection<String> estimatedAssets,
    Benchmark cdi,
    Benchmark ipca,
    BigDecimal realReturnPercent) {

  public record Benchmark(BigDecimal percent, LocalDate coveredUntil) {}
}
