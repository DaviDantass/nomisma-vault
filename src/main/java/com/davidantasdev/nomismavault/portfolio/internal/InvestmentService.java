package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.marketdata.AssetQuoteDTO;
import com.davidantasdev.nomismavault.marketdata.MarketDataService;
import com.davidantasdev.nomismavault.shared.Decimals;
import com.davidantasdev.nomismavault.shared.MarketDataNotFoundException;
import com.davidantasdev.nomismavault.shared.MarketDataRateLimitException;
import com.davidantasdev.nomismavault.shared.MarketDataUnavailableException;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvestmentService {
  private final InvestmentRepository investmentRepository;
  private final InvestmentMapper investmentMapper;
  private final MarketDataService marketDataService;
  private final PortfolioAccessService portfolioAccessService;

  public InvestmentService(
      InvestmentRepository investmentRepository,
      InvestmentMapper investmentMapper,
      MarketDataService marketDataService,
      PortfolioAccessService portfolioAccessService) {
    this.investmentRepository = investmentRepository;
    this.investmentMapper = investmentMapper;
    this.marketDataService = marketDataService;
    this.portfolioAccessService = portfolioAccessService;
  }

  /**
   * Calcula o P&amp;L usando a cotação atual quando disponível. Se o provedor de mercado falhar, a
   * posição continua consultável com a última cotação persistida no ativo; sem ela, o preço médio
   * evita interromper a consulta.
   */
  @Transactional(readOnly = true)
  public InvestmentWithPnLResponse getInvestmentWithPnL(Long portfolioId, Long investmentId) {
    Portfolio portfolio = portfolioAccessService.getOwnedPortfolio(portfolioId);

    Investment investment =
        investmentRepository
            .findByIdAndPortfolio(investmentId, portfolio)
            .orElseThrow(() -> new ResourceNotFoundException("Posição não encontrada"));

    Asset asset = investment.getAsset();
    BigDecimal currentPrice;
    boolean usingFallbackPrice = false;
    try {
      AssetQuoteDTO quote = marketDataService.getQuote(asset.getTicker());
      currentPrice = quote.price();
    } catch (MarketDataUnavailableException
        | MarketDataRateLimitException
        | MarketDataNotFoundException exception) {
      currentPrice =
          asset.getCurrentPrice() != null ? asset.getCurrentPrice() : investment.getAveragePrice();
      usingFallbackPrice = true;
    }

    return new InvestmentWithPnLResponse(
        investment.getId(),
        asset.getTicker(),
        Decimals.plain(investment.getQuantity()),
        Decimals.plain(investment.getAveragePrice()),
        Decimals.plain(currentPrice),
        investment.calculateTotalInvested(),
        investment.calculateMarketValue(currentPrice),
        investment.calculateProfitLoss(currentPrice),
        investment.calculateProfitLossPercent(currentPrice),
        usingFallbackPrice);
  }

  @Transactional(readOnly = true)
  public Page<InvestmentResponse> findAllByPortfolio(Long portfolioId, Pageable pageable) {
    Portfolio portfolio = portfolioAccessService.getOwnedPortfolio(portfolioId);

    return investmentRepository
        .findAllByPortfolio(portfolio, pageable)
        .map(investmentMapper::toResponse);
  }

  @Transactional(readOnly = true)
  public InvestmentResponse findById(Long portfolioId, Long investmentId) {
    Portfolio portfolio = portfolioAccessService.getOwnedPortfolio(portfolioId);

    Investment investment =
        investmentRepository
            .findByIdAndPortfolio(investmentId, portfolio)
            .orElseThrow(() -> new ResourceNotFoundException("Posição não encontrada"));

    return investmentMapper.toResponse(investment);
  }
}
