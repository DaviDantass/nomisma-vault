package com.davidantasdev.nomismavault.security;

import com.davidantasdev.nomismavault.entity.Portfolio;
import com.davidantasdev.nomismavault.exception.ResourceNotFoundException;
import com.davidantasdev.nomismavault.repository.PortfolioRepository;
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

  /** Carteira alheia responde como inexistente, para não revelar que o id é válido. */
  @Transactional(readOnly = true)
  public Portfolio getOwnedPortfolio(Long portfolioId) {
    return portfolioRepository
        .findActiveByIdAndUserId(portfolioId, authenticatedUserProvider.getCurrentUserId())
        .orElseThrow(() -> new ResourceNotFoundException("Carteira não encontrada"));
  }

  /** Além de conferir o dono, enfileira as escritas concorrentes na mesma carteira. */
  @Transactional(propagation = Propagation.MANDATORY)
  public Portfolio lockOwnedPortfolio(Long portfolioId) {
    return portfolioRepository
        .findActiveOwnedForUpdate(portfolioId, authenticatedUserProvider.getCurrentUserId())
        .orElseThrow(() -> new ResourceNotFoundException("Carteira não encontrada"));
  }
}
