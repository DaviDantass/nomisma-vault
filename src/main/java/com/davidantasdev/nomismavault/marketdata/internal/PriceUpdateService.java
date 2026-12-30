package com.davidantasdev.nomismavault.marketdata.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.AssetCatalog;
import com.davidantasdev.nomismavault.catalog.PriceRecorder;
import com.davidantasdev.nomismavault.marketdata.MarketDataService;
import com.davidantasdev.nomismavault.shared.MarketDataRateLimitException;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Busca cotações e as registra, uma transação por ativo.
 *
 * <p>A chamada HTTP fica fora da transação para não prender uma conexão do banco enquanto o
 * provedor responde.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PriceUpdateService {

  private static final Comparator<Asset> OLDEST_ATTEMPT_FIRST =
      Comparator.comparing(
          Asset::getLastQuoteAttemptAt,
          Comparator.nullsFirst(Comparator.<LocalDateTime>naturalOrder()));

  private final MarketDataService marketDataService;
  private final PriceRecorder priceRecorder;
  private final AssetCatalog assetCatalog;

  /**
   * @param limit máximo de consultas; os ativos há mais tempo sem tentativa têm prioridade
   */
  public void update(Collection<Asset> assets, int limit) {
    List<Asset> selected = assets.stream().sorted(OLDEST_ATTEMPT_FIRST).limit(limit).toList();
    if (selected.size() < assets.size()) {
      log.warn("Quote limit reached: updating {} of {} assets", selected.size(), assets.size());
    }
    for (Asset asset : selected) {
      assetCatalog.markQuoteAttempt(asset.getId());
      try {
        priceRecorder.record(asset.getId(), marketDataService.getQuote(asset.getTicker()).price());
      } catch (MarketDataRateLimitException exception) {
        log.warn("Provider quota exhausted; stopping this run");
        return;
      } catch (RuntimeException exception) {
        log.error("Failed to update {}: {}", asset.getTicker(), exception.getMessage());
      }
    }
  }
}
