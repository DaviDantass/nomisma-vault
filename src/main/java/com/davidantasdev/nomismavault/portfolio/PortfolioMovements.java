package com.davidantasdev.nomismavault.portfolio;

import java.time.LocalDate;
import java.util.List;

public interface PortfolioMovements {

  /** Trades and income of a portfolio owned by the authenticated user, oldest first. */
  List<Movement> until(Long portfolioId, LocalDate date);
}
