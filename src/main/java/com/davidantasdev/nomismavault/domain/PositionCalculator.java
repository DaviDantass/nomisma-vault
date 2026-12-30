package com.davidantasdev.nomismavault.domain;

import com.davidantasdev.nomismavault.entity.Transaction;
import com.davidantasdev.nomismavault.entity.enums.TransactionType;
import com.davidantasdev.nomismavault.exception.BusinessException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Única implementação da regra de posição: percorre as transações de um ativo por data.
 *
 * <p>As transações são os fatos e a posição é uma conclusão. Recalcular sempre a partir delas
 * garante o mesmo resultado, não importa a ordem de cadastro.
 *
 * <ul>
 *   <li>Compra: preço e taxa entram no custo.
 *   <li>Venda: reduz a quantidade e não altera o preço médio.
 *   <li>Saldo zerado: a próxima compra começa uma posição nova.
 * </ul>
 */
public final class PositionCalculator {

  /** No mesmo dia vale a ordem de cadastro. */
  private static final Comparator<Transaction> CHRONOLOGICAL =
      Comparator.comparing(Transaction::getTransactionDate).thenComparing(Transaction::getId);

  private PositionCalculator() {}

  /** {@code openedAt} é nulo quando não há saldo. */
  public record Position(BigDecimal quantity, BigDecimal averagePrice, LocalDate openedAt) {

    static final Position EMPTY = new Position(BigDecimal.ZERO, BigDecimal.ZERO, null);

    public boolean isOpen() {
      return quantity.signum() > 0;
    }
  }

  /**
   * @throws BusinessException se em algum momento a venda superar o saldo existente naquela data
   */
  public static Position replay(Collection<Transaction> transactions) {
    List<Transaction> ordered = transactions.stream().sorted(CHRONOLOGICAL).toList();
    BigDecimal quantity = BigDecimal.ZERO;
    BigDecimal cost = BigDecimal.ZERO;
    LocalDate openedAt = null;

    for (Transaction transaction : ordered) {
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
      if (remaining.signum() == 0) {
        cost = BigDecimal.ZERO;
        openedAt = null;
      } else {
        cost = cost.multiply(remaining).divide(quantity, MathContext.DECIMAL128);
      }
      quantity = remaining;
    }

    if (quantity.signum() == 0) {
      return Position.EMPTY;
    }
    return new Position(
        quantity, cost.divide(quantity, Decimals.PRICE_SCALE, RoundingMode.HALF_UP), openedAt);
  }

  /** Quanto o comprador pagou ou o vendedor recebeu, já com as taxas. */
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
