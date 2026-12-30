package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.AssetCatalog;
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
  private final AssetCatalog assetCatalog;

  /** Requires an open transaction holding the portfolio lock. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void recalculate(Portfolio portfolio, Asset asset) {
    Position position =
        PositionCalculator.replay(
            transactionRepository.findAllByPortfolioAndAsset(portfolio, asset),
            assetCatalog.splitsOf(asset.getId()));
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
      if (!tryRecalculate(portfolio, asset)) {
        invalid++;
      }
    }
    return invalid;
  }

  /** An invalid history must not let one portfolio block a split that affects all of them. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void recalculateAll(Long assetId) {
    Asset asset = assetCatalog.get(assetId);
    for (Long portfolioId : transactionRepository.findPortfolioIdsByAsset(assetId)) {
      tryRecalculate(portfolioRepository.findByIdForUpdate(portfolioId).orElseThrow(), asset);
    }
  }

  private boolean tryRecalculate(Portfolio portfolio, Asset asset) {
    try {
      recalculate(portfolio, asset);
      return true;
    } catch (BusinessException exception) {
      log.warn(
          "Invalid history: portfolio {}, asset {}: {}",
          portfolio.getId(),
          asset.getTicker(),
          exception.getMessage());
      return false;
    }
  }
}
