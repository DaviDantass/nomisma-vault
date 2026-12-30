package com.davidantasdev.nomismavault.analytics.internal;

import com.davidantasdev.nomismavault.catalog.ObservedPrice;
import com.davidantasdev.nomismavault.catalog.Split;
import com.davidantasdev.nomismavault.portfolio.Movement;
import com.davidantasdev.nomismavault.portfolio.Movement.Kind;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Values a portfolio at the close of any day, using only prices known by then. */
public final class Valuation {

  /** Covers weekends and long holidays. */
  private static final int FRESH_DAYS = 7;

  private final Map<Long, History> histories = new HashMap<>();
  private final Set<String> estimatedTickers = new TreeSet<>();

  private record Price(BigDecimal value, boolean observed) {}

  private record History(
      String ticker, List<Movement> trades, List<Split> splits, TreeMap<LocalDate, Price> prices) {}

  /**
   * @param movements oldest first
   * @param splits oldest first for each asset
   */
  public Valuation(
      List<Movement> movements, Map<Long, List<Split>> splits, Collection<ObservedPrice> observed) {
    for (Movement movement : movements) {
      if (movement.kind() == Kind.INCOME) {
        continue;
      }
      History history =
          histories.computeIfAbsent(
              movement.assetId(),
              id ->
                  new History(
                      movement.ticker(),
                      new ArrayList<>(),
                      splits.getOrDefault(id, List.of()),
                      new TreeMap<>()));
      history.trades().add(movement);
      history.prices().put(movement.date(), new Price(movement.unitPrice(), false));
    }
    for (ObservedPrice price : observed) {
      History history = histories.get(price.assetId());
      if (history != null) {
        history.prices().put(price.date(), new Price(price.price(), true));
      }
    }
  }

  public BigDecimal at(LocalDate date) {
    BigDecimal total = BigDecimal.ZERO;
    for (History history : histories.values()) {
      BigDecimal quantity = quantityAt(history, date);
      if (quantity.signum() > 0) {
        total = total.add(quantity.multiply(priceAt(history, date)));
      }
    }
    return total;
  }

  /** Assets valued so far with a trade price or with a stale observation. */
  public Set<String> estimatedTickers() {
    return estimatedTickers;
  }

  private static BigDecimal quantityAt(History history, LocalDate date) {
    BigDecimal quantity = BigDecimal.ZERO;
    LocalDate previous = LocalDate.MIN;
    for (Movement trade : history.trades()) {
      if (trade.date().isAfter(date)) {
        break;
      }
      quantity = adjustQuantity(history, quantity, previous, trade.date());
      quantity =
          trade.kind() == Kind.BUY
              ? quantity.add(trade.quantity())
              : quantity.subtract(trade.quantity());
      previous = trade.date();
    }
    return adjustQuantity(history, quantity, previous, date);
  }

  private static BigDecimal adjustQuantity(
      History history, BigDecimal quantity, LocalDate after, LocalDate until) {
    for (Split split : history.splits()) {
      if (isBetween(split, after, until)) {
        quantity = split.adjustQuantity(quantity);
      }
    }
    return quantity;
  }

  private BigDecimal priceAt(History history, LocalDate date) {
    Map.Entry<LocalDate, Price> latest = history.prices().floorEntry(date);
    if (!latest.getValue().observed() || latest.getKey().plusDays(FRESH_DAYS).isBefore(date)) {
      estimatedTickers.add(history.ticker());
    }
    BigDecimal price = latest.getValue().value();
    for (Split split : history.splits()) {
      if (isBetween(split, latest.getKey(), date)) {
        price = split.adjustPrice(price);
      }
    }
    return price;
  }

  private static boolean isBetween(Split split, LocalDate after, LocalDate until) {
    return split.effectiveDate().isAfter(after) && !split.effectiveDate().isAfter(until);
  }
}
