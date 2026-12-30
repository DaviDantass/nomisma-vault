package com.davidantasdev.nomismavault.marketdata.internal;

import com.davidantasdev.nomismavault.catalog.AssetCatalog;
import com.davidantasdev.nomismavault.marketdata.ClosingPricesUpdated;
import com.davidantasdev.nomismavault.marketdata.MonitoredAssets;
import com.davidantasdev.nomismavault.shared.ClockConfig;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Os horários e limites padrão cabem em 1.000 consultas por mês; veja application.properties. */
@Component
public class PriceUpdateScheduler {

  private final List<MonitoredAssets> sources;
  private final AssetCatalog assetCatalog;
  private final PriceUpdateService priceUpdateService;
  private final ApplicationEventPublisher events;
  private final Clock clock;
  private final int closeLimit;
  private final int alertLimit;

  public PriceUpdateScheduler(
      List<MonitoredAssets> sources,
      AssetCatalog assetCatalog,
      PriceUpdateService priceUpdateService,
      ApplicationEventPublisher events,
      Clock clock,
      @Value("${market-data.close.max-quotes}") int closeLimit,
      @Value("${market-data.alerts.max-quotes}") int alertLimit) {
    this.sources = sources;
    this.assetCatalog = assetCatalog;
    this.priceUpdateService = priceUpdateService;
    this.events = events;
    this.clock = clock;
    this.closeLimit = closeLimit;
    this.alertLimit = alertLimit;
  }

  @Scheduled(cron = "${market-data.close.cron}", zone = ClockConfig.BUSINESS_ZONE)
  public void updateClosingPrices() {
    update(source -> true, closeLimit);
    events.publishEvent(new ClosingPricesUpdated(LocalDate.now(clock)));
  }

  @Scheduled(cron = "${market-data.alerts.cron}", zone = ClockConfig.BUSINESS_ZONE)
  public void updatePricesWithActiveAlerts() {
    update(MonitoredAssets::needsIntradayQuotes, alertLimit);
  }

  private void update(Predicate<MonitoredAssets> filter, int limit) {
    Set<Long> assetIds =
        sources.stream()
            .filter(filter)
            .flatMap(source -> source.assetIds().stream())
            .collect(Collectors.toSet());
    priceUpdateService.update(assetCatalog.findAll(assetIds), limit);
  }
}
