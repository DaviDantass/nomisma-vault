package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.catalog.Split;
import com.davidantasdev.nomismavault.shared.BusinessException;
import com.davidantasdev.nomismavault.shared.Decimals;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;

/** Replays transactions by date, so the order in which they were entered does not matter. */
public final class PositionCalculator {

  /** Same-day transactions follow registration order. */
  private static final Comparator<Transaction> CHRONOLOGICAL =
      Comparator.comparing(Transaction::getTransactionDate).thenComparing(Transaction::getId);

  private PositionCalculator() {}

  /** {@code openedAt} is null when nothing is held. */
  public record Position(BigDecimal quantity, BigDecimal averagePrice, LocalDate openedAt) {

    static final Position EMPTY = new Position(BigDecimal.ZERO, BigDecimal.ZERO, null);

    public boolean isOpen() {
      return quantity.signum() > 0;
    }
  }

  /** Amounts are in cents, so {@code profit} always equals {@code proceeds - cost}. */
  public record Sale(Transaction transaction, BigDecimal proceeds, BigDecimal cost) {
    public BigDecimal profit() {
      return proceeds.subtract(cost);
    }
  }

  /**
   * @param splits oldest first
   */
  public static Position replay(Collection<Transaction> transactions, List<Split> splits) {
    return replay(transactions, splits, sale -> {});
  }

  public static List<Sale> sales(Collection<Transaction> transactions, List<Split> splits) {
    List<Sale> sales = new ArrayList<>();
    replay(transactions, splits, sales::add);
    return sales;
  }

  private static Position replay(
      Collection<Transaction> transactions, List<Split> splits, Consumer<Sale> onSale) {
    Deque<Split> pending = new ArrayDeque<>(splits);
    List<Transaction> ordered = transactions.stream().sorted(CHRONOLOGICAL).toList();
    BigDecimal quantity = BigDecimal.ZERO;
    BigDecimal cost = BigDecimal.ZERO;
    LocalDate openedAt = null;

    for (Transaction transaction : ordered) {
      while (!pending.isEmpty()
          && !pending.peek().effectiveDate().isAfter(transaction.getTransactionDate())) {
        quantity = pending.poll().adjustQuantity(quantity);
      }
      BigDecimal traded = transaction.getQuantity();
      if (transaction.getType() == TransactionType.BUY) {
        if (openedAt == null) {
          openedAt = transaction.getTransactionDate();
        }
        quantity = quantity.add(traded);
        cost = cost.add(traded.multiply(transaction.getPrice())).add(feesOf(transaction));
        continue;
      }

      BigDecimal remaining = quantity.subtract(traded);
      if (remaining.signum() < 0) {
        throw new BusinessException(
            "Quantidade insuficiente em %s: saldo %s, venda %s"
                .formatted(
                    transaction.getTransactionDate(),
                    Decimals.plain(quantity).toPlainString(),
                    Decimals.plain(traded).toPlainString()));
      }
      BigDecimal remainingCost =
          remaining.signum() == 0
              ? BigDecimal.ZERO
              : cost.multiply(remaining).divide(quantity, MathContext.DECIMAL128);
      onSale.accept(
          new Sale(
              transaction,
              netAmount(transaction),
              Decimals.money(cost).subtract(Decimals.money(remainingCost))));
      if (remaining.signum() == 0) {
        openedAt = null;
      }
      cost = remainingCost;
      quantity = remaining;
    }

    for (Split split : pending) {
      quantity = split.adjustQuantity(quantity);
    }
    if (quantity.signum() == 0) {
      return Position.EMPTY;
    }
    return new Position(
        quantity, cost.divide(quantity, Decimals.PRICE_SCALE, RoundingMode.HALF_UP), openedAt);
  }

  public static BigDecimal netAmount(Transaction transaction) {
    BigDecimal gross = transaction.getQuantity().multiply(transaction.getPrice());
    BigDecimal fees = feesOf(transaction);
    return Decimals.money(
        transaction.getType() == TransactionType.BUY ? gross.add(fees) : gross.subtract(fees));
  }

  private static BigDecimal feesOf(Transaction transaction) {
    return transaction.getFees() == null ? BigDecimal.ZERO : transaction.getFees();
  }
}
