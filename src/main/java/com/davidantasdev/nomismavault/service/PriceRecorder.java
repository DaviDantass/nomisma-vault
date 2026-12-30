package com.davidantasdev.nomismavault.service;

import com.davidantasdev.nomismavault.entity.Asset;
import com.davidantasdev.nomismavault.entity.PriceHistory;
import com.davidantasdev.nomismavault.exception.ResourceNotFoundException;
import com.davidantasdev.nomismavault.repository.AssetRepository;
import com.davidantasdev.nomismavault.repository.PriceAlertRepository;
import com.davidantasdev.nomismavault.repository.PriceHistoryRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registra um preço observado: última cotação, histórico do dia e alertas atingidos. */
@Service
@RequiredArgsConstructor
@Slf4j
public class PriceRecorder {

  private final AssetRepository assetRepository;
  private final PriceHistoryRepository priceHistoryRepository;
  private final PriceAlertRepository priceAlertRepository;
  private final Clock clock;

  /** O histórico guarda um preço por dia: o último observado. */
  @Transactional
  public void record(Long assetId, BigDecimal price) {
    LocalDateTime now = LocalDateTime.now(clock);
    Asset asset =
        assetRepository
            .findById(assetId)
            .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado"));
    asset.updateLastKnownPrice(price, now);

    PriceHistory history =
        priceHistoryRepository
            .findByAssetIdAndDate(assetId, now.toLocalDate())
            .orElseGet(PriceHistory::new);
    history.setAsset(asset);
    history.setDate(now.toLocalDate());
    history.setPrice(price);
    priceHistoryRepository.save(history);

    int triggered = priceAlertRepository.triggerReached(assetId, price, now);
    if (triggered > 0) {
      log.info("{} alerts triggered for {} at {}", triggered, asset.getTicker(), price);
    }
  }
}
