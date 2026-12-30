package com.davidantasdev.nomismavault.marketdata;

import java.util.Set;

/** Implementada pelos módulos que precisam de cotações atualizadas para alguns ativos. */
public interface MonitoredAssets {

  Set<Long> assetIds();

  /** Verdadeiro quando o preço de fechamento não basta e o ativo é consultado durante o pregão. */
  boolean needsIntradayQuotes();
}
