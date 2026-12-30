package com.davidantasdev.nomismavault.marketdata;

import java.time.LocalDate;

/** A busca dos preços de fechamento do dia terminou, mesmo que algum ativo tenha falhado. */
public record ClosingPricesUpdated(LocalDate date) {}
