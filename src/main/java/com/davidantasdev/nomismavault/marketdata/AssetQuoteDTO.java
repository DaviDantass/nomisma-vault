package com.davidantasdev.nomismavault.marketdata;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AssetQuoteDTO(
    String ticker,
    BigDecimal price,
    BigDecimal change,
    BigDecimal changePercent,
    LocalDateTime timestamp) {}
