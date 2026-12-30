package com.davidantasdev.nomismavault.catalog;

import com.davidantasdev.nomismavault.shared.Decimals;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Every {@code oldShares} became {@code newShares}, before trading on the effective date. */
public record Split(LocalDate effectiveDate, int oldShares, int newShares) {

  public BigDecimal adjustQuantity(BigDecimal quantity) {
    return scale(quantity, newShares, oldShares);
  }

  public BigDecimal adjustPrice(BigDecimal price) {
    return scale(price, oldShares, newShares);
  }

  public Split inverse() {
    return new Split(effectiveDate, newShares, oldShares);
  }

  private static BigDecimal scale(BigDecimal value, int multiplier, int divisor) {
    return value
        .multiply(BigDecimal.valueOf(multiplier))
        .divide(BigDecimal.valueOf(divisor), Decimals.PRICE_SCALE, RoundingMode.HALF_UP);
  }
}
