package com.davidantasdev.nomismavault.catalog.internal;

import java.time.LocalDate;

public record SplitResponse(Long id, LocalDate effectiveDate, int oldShares, int newShares) {

  static SplitResponse from(AssetSplit split) {
    return new SplitResponse(
        split.getId(), split.getEffectiveDate(), split.getOldShares(), split.getNewShares());
  }
}
