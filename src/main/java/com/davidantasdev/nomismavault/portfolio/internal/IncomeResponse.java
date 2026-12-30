package com.davidantasdev.nomismavault.portfolio.internal;

import java.math.BigDecimal;
import java.time.LocalDate;

public record IncomeResponse(
    Long id,
    Long assetId,
    String ticker,
    IncomeType type,
    BigDecimal grossAmount,
    BigDecimal taxWithheld,
    BigDecimal netAmount,
    LocalDate paymentDate) {

  static IncomeResponse from(Income income) {
    return new IncomeResponse(
        income.getId(),
        income.getAsset().getId(),
        income.getAsset().getTicker(),
        income.getType(),
        income.getGrossAmount(),
        income.getTaxWithheld(),
        income.getNetAmount(),
        income.getPaymentDate());
  }
}
