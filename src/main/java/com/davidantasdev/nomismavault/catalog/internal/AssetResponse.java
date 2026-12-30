package com.davidantasdev.nomismavault.catalog.internal;

import com.davidantasdev.nomismavault.catalog.RiskLevel;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AssetResponse(
    Long id,
    String ticker,
    String name,
    String categoryName,
    RiskLevel riskLevel,
    boolean active,
    BigDecimal currentPrice,
    LocalDateTime lastUpdate,
    LocalDateTime createdAt) {}
