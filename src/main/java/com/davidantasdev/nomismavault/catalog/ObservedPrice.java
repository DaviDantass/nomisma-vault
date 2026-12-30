package com.davidantasdev.nomismavault.catalog;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ObservedPrice(Long assetId, LocalDate date, BigDecimal price) {}
