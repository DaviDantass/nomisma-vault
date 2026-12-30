package com.davidantasdev.nomismavault.catalog;

import com.davidantasdev.nomismavault.catalog.internal.AssetRepository;
import com.davidantasdev.nomismavault.catalog.internal.PriceHistory;
import com.davidantasdev.nomismavault.catalog.internal.PriceHistoryRepository;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registra um preço observado: atualiza a última cotação e o histórico do dia e avisa os demais
 * módulos.
 */
@Service
@RequiredArgsConstructor
public class PriceRecorder {

  private final AssetRepository assetRepository;
  private final PriceHistoryRepository priceHistoryRepository;
  private final ApplicationEventPublisher events;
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

    events.publishEvent(new PriceUpdated(assetId, price, now));
  }
}
