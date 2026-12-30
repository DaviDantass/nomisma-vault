package com.davidantasdev.nomismavault.shared;

import java.math.BigDecimal;

/** Aplicada pelo MapStruct a todo BigDecimal: a API não expõe os zeros da escala do banco. */
public final class PlainDecimalMapper {

  private PlainDecimalMapper() {}

  public static BigDecimal toPlain(BigDecimal value) {
    return Decimals.plain(value);
  }
}
