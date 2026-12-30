package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.identity.AuthenticatedUserProvider;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PortfolioAccessService {

  private final PortfolioRepository portfolioRepository;
  private final AuthenticatedUserProvider authenticatedUserProvider;

  public PortfolioAccessService(
      PortfolioRepository portfolioRepository,
      AuthenticatedUserProvider authenticatedUserProvider) {
    this.portfolioRepository = portfolioRepository;
    this.authenticatedUserProvider = authenticatedUserProvider;
  }

  /** Reports another user's portfolio as missing, so valid ids are not disclosed. */
  @Transactional(readOnly = true)
  public Portfolio getOwnedPortfolio(Long portfolioId) {
    return portfolioRepository
        .findActiveByIdAndUserId(portfolioId, authenticatedUserProvider.getCurrentUserId())
        .orElseThrow(() -> new ResourceNotFoundException("Carteira não encontrada"));
  }

  /** Also serializes concurrent writes to the portfolio. */
  @Transactional(propagation = Propagation.MANDATORY)
  public Portfolio lockOwnedPortfolio(Long portfolioId) {
    return portfolioRepository
        .findActiveOwnedForUpdate(portfolioId, authenticatedUserProvider.getCurrentUserId())
        .orElseThrow(() -> new ResourceNotFoundException("Carteira não encontrada"));
  }
}
