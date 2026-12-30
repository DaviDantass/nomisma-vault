package com.davidantasdev.nomismavault.scheduler;

import com.davidantasdev.nomismavault.config.ClockConfig;
import com.davidantasdev.nomismavault.entity.Asset;
import com.davidantasdev.nomismavault.repository.InvestmentRepository;
import com.davidantasdev.nomismavault.repository.PriceAlertRepository;
import com.davidantasdev.nomismavault.service.PriceUpdateService;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Os horários e limites padrão cabem em 1.000 consultas por mês; veja application.properties. */
@Component
public class PriceUpdateScheduler {

  private final InvestmentRepository investmentRepository;
  private final PriceAlertRepository priceAlertRepository;
  private final PriceUpdateService priceUpdateService;
  private final int closeLimit;
  private final int alertLimit;

  public PriceUpdateScheduler(
      InvestmentRepository investmentRepository,
      PriceAlertRepository priceAlertRepository,
      PriceUpdateService priceUpdateService,
      @Value("${market-data.close.max-quotes}") int closeLimit,
      @Value("${market-data.alerts.max-quotes}") int alertLimit) {
    this.investmentRepository = investmentRepository;
    this.priceAlertRepository = priceAlertRepository;
    this.priceUpdateService = priceUpdateService;
    this.closeLimit = closeLimit;
    this.alertLimit = alertLimit;
  }

  @Scheduled(cron = "${market-data.close.cron}", zone = ClockConfig.BUSINESS_ZONE)
  public void updateClosingPrices() {
    Set<Asset> assets = new LinkedHashSet<>(investmentRepository.findDistinctAssetsInPortfolios());
    assets.addAll(priceAlertRepository.findDistinctAssetsWithActiveAlerts());
    priceUpdateService.update(assets, closeLimit);
  }

  @Scheduled(cron = "${market-data.alerts.cron}", zone = ClockConfig.BUSINESS_ZONE)
  public void updatePricesWithActiveAlerts() {
    priceUpdateService.update(
        priceAlertRepository.findDistinctAssetsWithActiveAlerts(), alertLimit);
  }
}
