package com.davidantasdev.nomismavault.portfolio;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * @param quantity zero for income
 * @param unitPrice null for income
 * @param amount money paid or received, after fees and taxes, always positive for purchases
 */
public record Movement(
    Long assetId,
    String ticker,
    LocalDate date,
    Kind kind,
    BigDecimal quantity,
    BigDecimal unitPrice,
    BigDecimal amount) {

  public enum Kind {
    BUY,
    SELL,
    INCOME
  }
}
