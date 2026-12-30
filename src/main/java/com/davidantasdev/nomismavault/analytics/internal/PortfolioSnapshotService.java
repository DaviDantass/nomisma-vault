package com.davidantasdev.nomismavault.analytics.internal;

import com.davidantasdev.nomismavault.marketdata.ClosingPricesUpdated;
import com.davidantasdev.nomismavault.portfolio.PortfolioSummaries;
import com.davidantasdev.nomismavault.portfolio.PortfolioSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Persiste a evolução diária das carteiras assim que os preços de fechamento chegam. */
@Service
@RequiredArgsConstructor
public class PortfolioSnapshotService {

  private final PortfolioSnapshotRepository snapshotRepository;
  private final PortfolioSummaries portfolioSummaries;

  @EventListener
  @Transactional
  public void on(ClosingPricesUpdated event) {
    for (PortfolioSummaryResponse summary : portfolioSummaries.ofAllUsers()) {
      snapshotRepository.insertIfAbsent(
          summary.portfolioId(),
          summary.totalInvested(),
          summary.currentValue(),
          summary.profitLoss(),
          summary.profitLossPercent(),
          event.date());
    }
  }
}
