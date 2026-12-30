package com.davidantasdev.nomismavault.alerts.internal;

import com.davidantasdev.nomismavault.alerts.AlertCounter;
import com.davidantasdev.nomismavault.catalog.AssetUsage;
import com.davidantasdev.nomismavault.catalog.PriceUpdated;
import com.davidantasdev.nomismavault.identity.AccountDeleted;
import com.davidantasdev.nomismavault.marketdata.MonitoredAssets;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/** Liga os alertas aos eventos e contratos dos outros módulos. */
@Component
@RequiredArgsConstructor
@Slf4j
class AlertIntegration implements AssetUsage, MonitoredAssets, AlertCounter {

  private final PriceAlertRepository priceAlertRepository;

  @Override
  public boolean usesAsset(Long assetId) {
    return priceAlertRepository.existsByAssetId(assetId);
  }

  @Override
  public Set<Long> assetIds() {
    return priceAlertRepository.findAssetIdsWithActiveAlerts();
  }

  @Override
  public boolean needsIntradayQuotes() {
    return true;
  }

  @Override
  public int countActive(Long userId) {
    return Math.toIntExact(priceAlertRepository.countByUserIdAndIsActiveTrue(userId));
  }

  /**
   * Roda depois que o preço foi salvo, em outra transação: uma falha aqui não desfaz o preço. Se o
   * disparo se perder, a próxima cotação avalia o alerta de novo.
   */
  @TransactionalEventListener
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void on(PriceUpdated event) {
    int triggered =
        priceAlertRepository.triggerReached(event.assetId(), event.price(), event.observedAt());
    if (triggered > 0) {
      log.info("{} alerts triggered for asset {} at {}", triggered, event.assetId(), event.price());
    }
  }

  @EventListener
  @Transactional(propagation = Propagation.MANDATORY)
  public void on(AccountDeleted event) {
    priceAlertRepository.deleteAllByUserId(event.userId());
  }
}
