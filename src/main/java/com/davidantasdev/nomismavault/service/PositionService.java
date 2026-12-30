package com.davidantasdev.nomismavault.service;

import com.davidantasdev.nomismavault.domain.PositionCalculator;
import com.davidantasdev.nomismavault.domain.PositionCalculator.Position;
import com.davidantasdev.nomismavault.entity.Asset;
import com.davidantasdev.nomismavault.entity.Investment;
import com.davidantasdev.nomismavault.entity.Portfolio;
import com.davidantasdev.nomismavault.exception.BusinessException;
import com.davidantasdev.nomismavault.repository.InvestmentRepository;
import com.davidantasdev.nomismavault.repository.PortfolioRepository;
import com.davidantasdev.nomismavault.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Mantém a posição gravada igual ao que as transações dizem. */
@Service
@RequiredArgsConstructor
@Slf4j
public class PositionService {

  private final TransactionRepository transactionRepository;
  private final InvestmentRepository investmentRepository;
  private final PortfolioRepository portfolioRepository;

  /** Exige uma transação aberta, com a carteira já travada por quem chama. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void recalculate(Portfolio portfolio, Asset asset) {
    Position position =
        PositionCalculator.replay(
            transactionRepository.findAllByPortfolioAndAsset(portfolio, asset));
    var stored = investmentRepository.findByPortfolioAndAsset(portfolio, asset);

    if (!position.isOpen()) {
      stored.ifPresent(investmentRepository::delete);
      return;
    }
    Investment investment = stored.orElseGet(Investment::new);
    investment.setPortfolio(portfolio);
    investment.setAsset(asset);
    investment.setQuantity(position.quantity());
    investment.setAveragePrice(position.averagePrice());
    investment.setPurchaseDate(position.openedAt());
    investmentRepository.save(investment);
  }

  /**
   * Refaz as posições de uma carteira. Históricos inválidos são registrados no log e mantidos como
   * estão, para correção manual.
   *
   * @return quantidade de ativos com histórico inválido
   */
  @Transactional
  public int rebuild(Long portfolioId) {
    Portfolio portfolio = portfolioRepository.findByIdForUpdate(portfolioId).orElseThrow();
    int invalid = 0;
    for (Asset asset : transactionRepository.findDistinctAssetsByPortfolio(portfolio)) {
      try {
        recalculate(portfolio, asset);
      } catch (BusinessException exception) {
        invalid++;
        log.warn(
            "Invalid history: portfolio {}, asset {}: {}",
            portfolioId,
            asset.getTicker(),
            exception.getMessage());
      }
    }
    return invalid;
  }
}
