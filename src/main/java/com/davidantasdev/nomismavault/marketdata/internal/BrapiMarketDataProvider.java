package com.davidantasdev.nomismavault.marketdata.internal;

import com.davidantasdev.nomismavault.marketdata.AssetInfoDTO;
import com.davidantasdev.nomismavault.marketdata.AssetQuoteDTO;
import org.springframework.stereotype.Component;

@Component
public class BrapiMarketDataProvider implements MarketDataProvider {

  private static final String PROVIDER = "brapi";

  private final BrapiClient brapiClient;
  private final ProviderGuard guard;

  public BrapiMarketDataProvider(BrapiClient brapiClient, ProviderGuard guard) {
    this.brapiClient = brapiClient;
    this.guard = guard;
  }

  @Override
  public AssetQuoteDTO getQuote(String ticker) {
    return guard.call(PROVIDER, () -> brapiClient.fetchAssetQuote(ticker));
  }

  @Override
  public AssetInfoDTO getAssetInfo(String ticker) {
    return guard.call(PROVIDER, () -> brapiClient.fetchAssetInfo(ticker));
  }
}
