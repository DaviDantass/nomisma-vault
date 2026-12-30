package com.davidantasdev.nomismavault.marketdata;

import java.util.Set;

public interface MonitoredAssets {

  Set<Long> assetIds();

  boolean needsIntradayQuotes();
}
