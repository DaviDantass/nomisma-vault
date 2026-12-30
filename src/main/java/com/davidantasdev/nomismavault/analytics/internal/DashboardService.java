package com.davidantasdev.nomismavault.analytics.internal;

import com.davidantasdev.nomismavault.alerts.AlertCounter;
import com.davidantasdev.nomismavault.portfolio.PortfolioSummaries;
import com.davidantasdev.nomismavault.portfolio.PortfolioSummaryResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DashboardService {
  private final PortfolioSummaries portfolioSummaries;
  private final AlertCounter alertCounter;

  @Transactional(readOnly = true)
  public DashboardResponse getForUser(Long userId) {
    List<PortfolioSummaryResponse> portfolios = portfolioSummaries.ofUser(userId);
    BigDecimal invested =
        portfolios.stream()
            .map(PortfolioSummaryResponse::totalInvested)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal value =
        portfolios.stream()
            .map(PortfolioSummaryResponse::currentValue)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal pnl = value.subtract(invested);
    BigDecimal percent =
        invested.signum() == 0
            ? BigDecimal.ZERO
            : pnl.divide(invested, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
    return new DashboardResponse(
        portfolios.size(),
        alertCounter.countActive(userId),
        invested,
        value,
        pnl,
        percent,
        portfolios);
  }
}
