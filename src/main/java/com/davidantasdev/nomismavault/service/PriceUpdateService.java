package com.davidantasdev.nomismavault.service;

import com.davidantasdev.nomismavault.entity.Asset;
import com.davidantasdev.nomismavault.exception.MarketDataRateLimitException;
import com.davidantasdev.nomismavault.marketdata.MarketDataService;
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

  private static final Comparator<Asset> OLDEST_QUOTE_FIRST =
      Comparator.comparing(
          Asset::getLastUpdate, Comparator.nullsFirst(Comparator.<LocalDateTime>naturalOrder()));

  private final MarketDataService marketDataService;
  private final PriceRecorder priceRecorder;

  /**
   * @param limit máximo de consultas; os ativos há mais tempo sem cotação têm prioridade
   */
  public void update(Collection<Asset> assets, int limit) {
    List<Asset> selected = assets.stream().sorted(OLDEST_QUOTE_FIRST).limit(limit).toList();
    if (selected.size() < assets.size()) {
      log.warn("Quote limit reached: updating {} of {} assets", selected.size(), assets.size());
    }
    for (Asset asset : selected) {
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
