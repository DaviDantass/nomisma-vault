package com.davidantasdev.nomismavault.portfolio;

import java.math.BigDecimal;

public record PortfolioSummaryResponse(
    Long portfolioId,
    String portfolioName,
    int positionsCount,
    BigDecimal totalInvested,
    BigDecimal currentValue,
    BigDecimal profitLoss,
    BigDecimal profitLossPercent) {}
