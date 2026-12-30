package com.davidantasdev.nomismavault.marketdata.internal;

import java.math.BigDecimal;

public record BrapiQuote(
    String symbol,
    String longName,
    BigDecimal regularMarketPrice,
    BigDecimal regularMarketChange,
    BigDecimal regularMarketChangePercent) {}
