package com.davidantasdev.nomismavault.analytics.internal;

import com.davidantasdev.nomismavault.portfolio.PortfolioSummaries;
import com.davidantasdev.nomismavault.portfolio.PortfolioSummaryResponse;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Persiste a evolução diária da carteira usando somente valores já conhecidos localmente. */
@Service
@RequiredArgsConstructor
public class PortfolioSnapshotService {
  private final PortfolioSnapshotRepository snapshotRepository;
  private final PortfolioSummaries portfolioSummaries;
  private final Clock clock;

  @Transactional
  public void captureDailySnapshots() {
    LocalDate today = LocalDate.now(clock);
    for (PortfolioSummaryResponse summary : portfolioSummaries.ofAllUsers()) {
      if (snapshotRepository.existsByPortfolioIdAndSnapshotDate(summary.portfolioId(), today)) {
        continue;
      }
      snapshotRepository.save(
          new PortfolioSnapshot(
              summary.portfolioId(),
              summary.totalInvested(),
              summary.currentValue(),
              summary.profitLoss(),
              summary.profitLossPercent(),
              today));
    }
  }
}
