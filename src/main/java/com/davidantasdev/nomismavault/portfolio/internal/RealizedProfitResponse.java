package com.davidantasdev.nomismavault.portfolio.internal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * @param invalidAssets assets left out because their history sells more than was held
 */
public record RealizedProfitResponse(
    BigDecimal proceeds,
    BigDecimal cost,
    BigDecimal profit,
    List<AssetResult> assets,
    List<String> invalidAssets) {

  /**
   * @param closed whether nothing of the asset is held today
   */
  public record AssetResult(
      Long assetId,
      String ticker,
      boolean closed,
      BigDecimal proceeds,
      BigDecimal cost,
      BigDecimal profit,
      List<SaleResult> sales) {}

  public record SaleResult(
      Long transactionId,
      LocalDate date,
      BigDecimal quantity,
      BigDecimal proceeds,
      BigDecimal cost,
      BigDecimal profit) {}
}
