package com.davidantasdev.nomismavault.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Regras únicas de escala: contas com precisão, arredondamento só na saída. */
public final class Decimals {

  public static final int PRICE_SCALE = 8;
  private static final int MONEY_SCALE = 2;

  private Decimals() {}

  /** Valor em reais, com centavos. */
  public static BigDecimal money(BigDecimal value) {
    return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
  }

  /** Remove zeros à direita sem usar notação científica: 25.00000000 vira 25. */
  public static BigDecimal plain(BigDecimal value) {
    if (value == null) {
      return null;
    }
    BigDecimal stripped = value.stripTrailingZeros();
    return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
  }
}
