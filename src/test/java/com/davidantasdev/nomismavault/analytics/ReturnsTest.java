package com.davidantasdev.nomismavault.analytics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.davidantasdev.nomismavault.analytics.internal.Returns;
import com.davidantasdev.nomismavault.analytics.internal.Returns.CashFlow;
import com.davidantasdev.nomismavault.analytics.internal.Valuation;
import com.davidantasdev.nomismavault.catalog.ObservedPrice;
import com.davidantasdev.nomismavault.catalog.Split;
import com.davidantasdev.nomismavault.portfolio.Movement;
import com.davidantasdev.nomismavault.portfolio.Movement.Kind;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ReturnsTest {

  private static final LocalDate START = LocalDate.parse("2026-01-01");
  private static final LocalDate END = LocalDate.parse("2026-03-31");

  @Test
  void internalRateMatchesTheExampleInTheExcelDocumentation() {
    var rate =
        Returns.annualInternalRate(
            List.of(
                flow("2008-01-01", "-10000"),
                flow("2008-03-01", "2750"),
                flow("2008-10-30", "4250"),
                flow("2009-02-15", "3250"),
                flow("2009-04-01", "2750")));

    assertEquals(0.373362535, rate.orElseThrow(), 1e-8);
  }

  @Test
  void internalRateIsAbsentWithoutASolution() {
    assertTrue(Returns.annualInternalRate(List.of()).isEmpty());
    assertTrue(
        Returns.annualInternalRate(List.of(flow("2026-01-01", "-10"), flow("2026-02-01", "0")))
            .isEmpty());
    assertTrue(
        Returns.annualInternalRate(List.of(flow("2026-01-01", "-10"), flow("2026-01-01", "12")))
            .isEmpty());
  }

  @Test
  void aLargeDepositDoesNotChangeTheTimeWeightedReturn() {
    List<ObservedPrice> prices =
        List.of(price("2026-01-01", "10"), price("2026-01-30", "12"), price("2026-03-31", "15"));

    // 10 -> 12 -> 15 is a 50% rise, however much was invested halfway.
    assertReturn("0.5", prices, List.of(buy("10", "10", "2026-01-01")), List.of());
    assertReturn(
        "0.5",
        prices,
        List.of(buy("10", "10", "2026-01-01"), buy("1000", "12", "2026-01-31")),
        List.of());
  }

  @Test
  void salesIncomeAndFeesAreIncluded() {
    Movement purchase =
        new Movement(1L, "T", START, Kind.BUY, new BigDecimal("10"), BigDecimal.TEN, big("125"));
    Movement income =
        new Movement(1L, "T", date("2026-02-01"), Kind.INCOME, BigDecimal.ZERO, null, big("10"));
    Movement sale =
        new Movement(1L, "T", END, Kind.SELL, new BigDecimal("10"), big("20"), big("198"));

    // (100 / 125) x (110 / 100) x (198 / 100) - 1
    assertReturn("0.7424", List.of(), List.of(purchase, income, sale), List.of());
  }

  @Test
  void aSplitIsNotALoss() {
    List<Split> splits = List.of(new Split(date("2026-02-01"), 1, 10));

    assertReturn("0", List.of(), List.of(buy("10", "100", "2026-01-01")), splits);
    assertReturn(
        "0.2", List.of(price("2026-03-31", "12")), List.of(buy("10", "100", "2026-01-01")), splits);
  }

  @Test
  void tradePricesAndStaleObservationsAreFlagged() {
    List<Movement> movements = List.of(buy("1", "10", "2026-01-01"));
    assertEquals(1, estimatedAt(movements, List.of(), "2026-01-01"));
    assertEquals(0, estimatedAt(movements, List.of(price("2026-01-02", "11")), "2026-01-09"));
    assertEquals(1, estimatedAt(movements, List.of(price("2026-01-02", "11")), "2026-01-10"));
  }

  private static int estimatedAt(
      List<Movement> movements, List<ObservedPrice> prices, String date) {
    Valuation valuation = new Valuation(movements, Map.of(), prices);
    valuation.at(date(date));
    return valuation.estimatedTickers().size();
  }

  private static void assertReturn(
      String expected, List<ObservedPrice> prices, List<Movement> movements, List<Split> splits) {
    Valuation valuation = new Valuation(movements, Map.of(1L, splits), prices);
    BigDecimal actual = Returns.timeWeighted(movements, valuation::at, START, END).orElseThrow();
    assertEquals(Double.parseDouble(expected), actual.doubleValue(), 1e-12);
  }

  private static Movement buy(String quantity, String price, String date) {
    BigDecimal amount = big(quantity).multiply(big(price));
    return new Movement(1L, "T", date(date), Kind.BUY, big(quantity), big(price), amount);
  }

  private static ObservedPrice price(String date, String price) {
    return new ObservedPrice(1L, date(date), big(price));
  }

  private static CashFlow flow(String date, String amount) {
    return new CashFlow(date(date), big(amount));
  }

  private static LocalDate date(String date) {
    return LocalDate.parse(date);
  }

  private static BigDecimal big(String value) {
    return new BigDecimal(value);
  }
}
