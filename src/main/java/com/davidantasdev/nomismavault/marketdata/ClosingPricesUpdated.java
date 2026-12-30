package com.davidantasdev.nomismavault.marketdata;

import java.time.LocalDate;

/** Published when the run ends, even if some assets failed. */
public record ClosingPricesUpdated(LocalDate date) {}
