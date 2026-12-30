package com.davidantasdev.nomismavault.analytics.internal;

import com.davidantasdev.nomismavault.portfolio.PortfolioSummaryResponse;
import java.math.BigDecimal;
import java.util.List;

public record DashboardResponse(
    int portfoliosCount,
    int activeAlertsCount,
    BigDecimal totalInvested,
    BigDecimal currentValue,
    BigDecimal profitLoss,
    BigDecimal profitLossPercent,
    List<PortfolioSummaryResponse> portfolios) {}
