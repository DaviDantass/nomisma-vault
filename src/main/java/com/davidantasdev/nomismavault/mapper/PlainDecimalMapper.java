package com.davidantasdev.nomismavault.mapper;

import com.davidantasdev.nomismavault.domain.Decimals;
import java.math.BigDecimal;

/** Aplicada pelo MapStruct a todo BigDecimal: a API não expõe os zeros da escala do banco. */
final class PlainDecimalMapper {

  private PlainDecimalMapper() {}

  static BigDecimal toPlain(BigDecimal value) {
    return Decimals.plain(value);
  }
}
