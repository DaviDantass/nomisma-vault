package com.davidantasdev.nomismavault.portfolio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.davidantasdev.nomismavault.catalog.Split;
import com.davidantasdev.nomismavault.portfolio.internal.PositionCalculator;
import com.davidantasdev.nomismavault.portfolio.internal.PositionCalculator.Position;
import com.davidantasdev.nomismavault.portfolio.internal.Transaction;
import com.davidantasdev.nomismavault.portfolio.internal.TransactionType;
import com.davidantasdev.nomismavault.shared.BusinessException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.api.Test;

class PositionCalculatorTest {

  private long nextId = 1;

  @Test
  void backdatedPurchaseIsAppliedOnItsOwnDate() {
    Position position =
        replay(
            List.of(
                buy("10", "10", "0", "2026-01-10"),
                sell("5", "20", "0", "2026-03-10"),
                buy("10", "40", "0", "2026-02-10")));

    assertPosition("15", "25", "2026-01-10", position);
  }

  @Test
  void purchaseFeesIncreaseCostAndSaleFeesDoNot() {
    assertPosition("10", "10.5", "2026-01-10", replay(List.of(buy("10", "10", "5", "2026-01-10"))));
    assertPosition(
        "15",
        "25.25",
        "2026-01-10",
        replay(
            List.of(
                buy("10", "10", "5", "2026-01-10"),
                buy("10", "40", "0", "2026-02-10"),
                sell("5", "20", "3", "2026-03-10"))));
  }

  @Test
  void netAmountIsWhatWasPaidOrReceived() {
    assertEquals(
        new BigDecimal("97.00"), PositionCalculator.netAmount(sell("5", "20", "3", "2026-01-10")));
    assertEquals(
        new BigDecimal("103.00"), PositionCalculator.netAmount(buy("5", "20", "3", "2026-01-10")));
    assertEquals(
        new BigDecimal("100.00"), PositionCalculator.netAmount(buy("5", "20", null, "2026-01-10")));
  }

  @Test
  void sellingEverythingClosesThePositionAndTheNextPurchaseStartsOver() {
    Transaction first = buy("10", "10", "0", "2026-01-10");
    Transaction closing = sell("10", "50", "0", "2026-02-10");
    Position closed = replay(List.of(first, closing));
    assertFalse(closed.isOpen());
    assertNull(closed.openedAt());

    assertPosition(
        "2",
        "30",
        "2026-03-10",
        replay(List.of(first, closing, buy("2", "30", "0", "2026-03-10"))));
  }

  @Test
  void rejectsSalesAboveTheBalanceOnThatDate() {
    List<Transaction> soldTooEarly =
        List.of(buy("10", "10", "0", "2026-02-10"), sell("1", "10", "0", "2026-01-10"));
    assertThrows(BusinessException.class, () -> replay(soldTooEarly));
  }

  @Test
  void repeatingDecimalsDoNotAccumulateRoundingErrors() {
    List<Transaction> history = new ArrayList<>();
    history.add(buy("3", "33.33333333", "0.01", "2026-01-01"));
    for (int day = 2; day <= 21; day++) {
      history.add(sell("0.1", "50", "0", LocalDate.of(2026, 1, day).toString()));
    }
    // (3 x 33.33333333 + 0.01) / 3, unchanged by twenty sales
    assertPosition("1", "33.33666666", "2026-01-01", replay(history));
  }

  @RepeatedTest(50)
  void registrationOrderNeverChangesTheResult(RepetitionInfo repetition) {
    Random random = new Random(repetition.getCurrentRepetition());
    List<Transaction> history = new ArrayList<>();
    BigDecimal balance = BigDecimal.ZERO;
    for (int day = 0; day < 40; day++) {
      BigDecimal quantity = BigDecimal.valueOf(1 + random.nextInt(100_000), 4);
      String date = LocalDate.of(2025, 1, 1).plusDays(day).toString();
      String price = BigDecimal.valueOf(1 + random.nextInt(100_000), 2).toString();
      if (random.nextBoolean() && balance.compareTo(quantity) >= 0) {
        history.add(sell(quantity.toString(), price, "1", date));
        balance = balance.subtract(quantity);
      } else {
        history.add(buy(quantity.toString(), price, "1", date));
        balance = balance.add(quantity);
      }
    }
    Position expected = replay(history);
    Collections.shuffle(history, random);

    assertEquals(expected, replay(history));
    assertEquals(0, balance.compareTo(expected.quantity()));
  }

  private static void assertPosition(
      String quantity, String averagePrice, String openedAt, Position position) {
    assertEquals(0, new BigDecimal(quantity).compareTo(position.quantity()), position::toString);
    assertEquals(
        0, new BigDecimal(averagePrice).compareTo(position.averagePrice()), position::toString);
    assertEquals(LocalDate.parse(openedAt), position.openedAt());
  }

  private Transaction buy(String quantity, String price, String fees, String date) {
    return transaction(TransactionType.BUY, quantity, price, fees, date);
  }

  private Transaction sell(String quantity, String price, String fees, String date) {
    return transaction(TransactionType.SELL, quantity, price, fees, date);
  }

  private Transaction transaction(
      TransactionType type, String quantity, String price, String fees, String date) {
    Transaction transaction = new Transaction();
    transaction.setId(nextId++);
    transaction.setType(type);
    transaction.setQuantity(new BigDecimal(quantity));
    transaction.setPrice(new BigDecimal(price));
    transaction.setFees(fees == null ? null : new BigDecimal(fees));
    transaction.setTransactionDate(LocalDate.parse(date));
    return transaction;
  }

  @Test
  void splitsKeepTheTotalCostAndApplyBeforeSameDayTrades() {
    List<Split> splits = List.of(split("2026-02-01", 1, 10), split("2026-04-01", 5, 1));
    List<Transaction> history =
        List.of(
            buy("10", "100", "0", "2026-01-10"),
            buy("100", "20", "0", "2026-02-01"),
            sell("50", "20", "0", "2026-03-10"));

    // 10 -> 100 shares costing 1000, plus 100 costing 2000; then 150 -> 30 shares.
    assertPosition("30", "75", "2026-01-10", PositionCalculator.replay(history, splits));
  }

  @Test
  void aReverseSplitKeepsFractions() {
    assertPosition(
        "0.7",
        "100",
        "2026-01-10",
        PositionCalculator.replay(
            List.of(buy("7", "10", "0", "2026-01-10")), List.of(split("2026-02-01", 10, 1))));
  }

  private static Split split(String date, int oldShares, int newShares) {
    return new Split(LocalDate.parse(date), oldShares, newShares);
  }

  private static Position replay(Collection<Transaction> history) {
    return PositionCalculator.replay(history, List.of());
  }
}
