package com.davidantasdev.nomismavault.portfolio.internal;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public record IncomeSummaryResponse(
    BigDecimal grossAmount,
    BigDecimal taxWithheld,
    BigDecimal netAmount,
    List<MonthTotal> months,
    List<AssetTotal> assets) {

  public record MonthTotal(YearMonth month, BigDecimal netAmount) {}

  public record AssetTotal(Long assetId, String ticker, BigDecimal netAmount) {}
}
