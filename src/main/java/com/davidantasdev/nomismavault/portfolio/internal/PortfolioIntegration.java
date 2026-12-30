package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.catalog.AssetUsage;
import com.davidantasdev.nomismavault.catalog.SplitsChanged;
import com.davidantasdev.nomismavault.identity.AccountDeleted;
import com.davidantasdev.nomismavault.marketdata.MonitoredAssets;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class PortfolioIntegration implements AssetUsage, MonitoredAssets {

  private final PortfolioRepository portfolioRepository;
  private final InvestmentRepository investmentRepository;
  private final TransactionRepository transactionRepository;
  private final IncomeRepository incomeRepository;
  private final PositionService positionService;

  @Override
  public boolean usesAsset(Long assetId) {
    return transactionRepository.existsByAssetId(assetId)
        || investmentRepository.existsByAssetId(assetId)
        || incomeRepository.existsByAssetId(assetId);
  }

  @Override
  public Set<Long> assetIds() {
    return investmentRepository.findAssetIdsInActivePortfolios();
  }

  @Override
  public boolean needsIntradayQuotes() {
    return false;
  }

  /** Archiving first locks the portfolios, so trades in progress finish before the cleanup. */
  @EventListener
  @Transactional(propagation = Propagation.MANDATORY)
  public void on(AccountDeleted event) {
    portfolioRepository.archiveAndAnonymizeAllOf(event.userId(), event.when());
    transactionRepository.clearNotesOf(event.userId());
  }

  @EventListener
  @Transactional(propagation = Propagation.MANDATORY)
  public void on(SplitsChanged event) {
    positionService.recalculateAll(event.assetId());
  }
}
