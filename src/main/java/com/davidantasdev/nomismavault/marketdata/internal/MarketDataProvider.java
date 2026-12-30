package com.davidantasdev.nomismavault.marketdata.internal;

import com.davidantasdev.nomismavault.marketdata.AssetInfoDTO;
import com.davidantasdev.nomismavault.marketdata.AssetQuoteDTO;

public interface MarketDataProvider {

  AssetQuoteDTO getQuote(String ticker);

  AssetInfoDTO getAssetInfo(String ticker);
}
