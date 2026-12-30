package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.portfolio.internal.PositionCalculator.Position;
import com.davidantasdev.nomismavault.shared.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PositionService {

  private final TransactionRepository transactionRepository;
  private final InvestmentRepository investmentRepository;
  private final PortfolioRepository portfolioRepository;

  /** Requires an open transaction holding the portfolio lock. */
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
   * Logs and skips assets with an invalid history.
   *
   * @return number of skipped assets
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
