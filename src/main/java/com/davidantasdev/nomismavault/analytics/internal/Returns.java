package com.davidantasdev.nomismavault.analytics.internal;

import com.davidantasdev.nomismavault.portfolio.Movement;
import com.davidantasdev.nomismavault.portfolio.Movement.Kind;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.TreeMap;
import java.util.function.Function;

public final class Returns {

  private static final double LOWEST_RATE = -0.999999;
  private static final double HIGHEST_RATE = 1_000_000;
  private static final double DAYS_PER_YEAR = 365;

  private Returns() {}

  /** A positive amount was received by the investor; a negative one was invested. */
  public record CashFlow(LocalDate date, BigDecimal amount) {}

  /**
   * Time-weighted return, which ignores the size of deposits and withdrawals.
   *
   * <p>Purchases count at the start of their day; sales and income at the end.
   *
   * @return empty when nothing was invested in the period
   */
  public static Optional<BigDecimal> timeWeighted(
      List<Movement> movements,
      Function<LocalDate, BigDecimal> valueAt,
      LocalDate from,
      LocalDate to) {
    Map<LocalDate, BigDecimal[]> flows = new TreeMap<>();
    for (Movement movement : movements) {
      if (movement.date().isBefore(from) || movement.date().isAfter(to)) {
        continue;
      }
      BigDecimal[] day =
          flows.computeIfAbsent(
              movement.date(), date -> new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
      int direction = movement.kind() == Kind.BUY ? 0 : 1;
      day[direction] = day[direction].add(movement.amount());
    }

    BigDecimal previous = valueAt.apply(from.minusDays(1));
    boolean invested = previous.signum() > 0;
    BigDecimal growth = BigDecimal.ONE;
    for (var entry : flows.entrySet()) {
      BigDecimal before = valueAt.apply(entry.getKey().minusDays(1));
      growth = grow(growth, previous, before);
      BigDecimal bought = entry.getValue()[0];
      BigDecimal received = entry.getValue()[1];
      BigDecimal after = valueAt.apply(entry.getKey());
      growth = grow(growth, before.add(bought), after.add(received));
      invested |= bought.signum() > 0;
      previous = after;
    }
    growth = grow(growth, previous, valueAt.apply(to));
    return invested ? Optional.of(growth.subtract(BigDecimal.ONE)) : Optional.empty();
  }

  private static BigDecimal grow(BigDecimal growth, BigDecimal start, BigDecimal end) {
    return start.signum() > 0 ? growth.multiply(end).divide(start, MathContext.DECIMAL64) : growth;
  }

  /**
   * Annual internal rate of return for irregular dates (XIRR).
   *
   * @return empty when no rate balances the flows
   */
  public static OptionalDouble annualInternalRate(List<CashFlow> flows) {
    if (flows.isEmpty()) {
      return OptionalDouble.empty();
    }
    LocalDate start = flows.stream().map(CashFlow::date).min(LocalDate::compareTo).orElseThrow();
    boolean sameDay = flows.stream().allMatch(flow -> flow.date().equals(start));
    double low = LOWEST_RATE;
    double high = 1;
    double valueAtLow = presentValue(flows, start, low);
    while (presentValue(flows, start, high) * valueAtLow > 0 && high < HIGHEST_RATE) {
      high *= 10;
    }
    if (sameDay || !(presentValue(flows, start, high) * valueAtLow <= 0)) {
      return OptionalDouble.empty();
    }
    for (int i = 0; i < 200; i++) {
      double middle = (low + high) / 2;
      if (presentValue(flows, start, middle) * valueAtLow > 0) {
        low = middle;
      } else {
        high = middle;
      }
    }
    return OptionalDouble.of((low + high) / 2);
  }

  private static double presentValue(List<CashFlow> flows, LocalDate start, double rate) {
    double total = 0;
    for (CashFlow flow : flows) {
      double years = ChronoUnit.DAYS.between(start, flow.date()) / DAYS_PER_YEAR;
      total += flow.amount().doubleValue() / Math.pow(1 + rate, years);
    }
    return total;
  }
}
