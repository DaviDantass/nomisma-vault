package com.davidantasdev.nomismavault.catalog;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PriceUpdated(Long assetId, BigDecimal price, LocalDateTime observedAt) {}
