package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.catalog.AssetUsage;
import com.davidantasdev.nomismavault.identity.AccountDeleted;
import com.davidantasdev.nomismavault.marketdata.MonitoredAssets;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** O que carteiras oferecem aos outros módulos, sem que eles as conheçam. */
@Component
@RequiredArgsConstructor
class PortfolioIntegration implements AssetUsage, MonitoredAssets {

  private final PortfolioRepository portfolioRepository;
  private final InvestmentRepository investmentRepository;
  private final TransactionRepository transactionRepository;

  @Override
  public boolean usesAsset(Long assetId) {
    return transactionRepository.existsByAssetId(assetId)
        || investmentRepository.existsByAssetId(assetId);
  }

  @Override
  public Set<Long> assetIds() {
    return investmentRepository.findAssetIdsInActivePortfolios();
  }

  @Override
  public boolean needsIntradayQuotes() {
    return false;
  }

  /** Arquivar primeiro trava as carteiras: compras em andamento terminam antes da limpeza. */
  @EventListener
  @Transactional(propagation = Propagation.MANDATORY)
  public void on(AccountDeleted event) {
    portfolioRepository.archiveAndAnonymizeAllOf(event.userId(), event.when());
    transactionRepository.clearNotesOf(event.userId());
  }
}
