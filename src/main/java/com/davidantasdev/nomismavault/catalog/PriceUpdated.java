package com.davidantasdev.nomismavault.catalog;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Um novo preço foi registrado para o ativo. */
public record PriceUpdated(Long assetId, BigDecimal price, LocalDateTime observedAt) {}
