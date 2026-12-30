package com.davidantasdev.nomismavault.shared;

import java.math.BigDecimal;

/** Hides the zero padding of the database scale in API responses. */
public final class PlainDecimalMapper {

  private PlainDecimalMapper() {}

  public static BigDecimal toPlain(BigDecimal value) {
    return Decimals.plain(value);
  }
}
