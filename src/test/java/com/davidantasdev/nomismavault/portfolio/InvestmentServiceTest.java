package com.davidantasdev.nomismavault.portfolio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.InvestmentCategory;
import com.davidantasdev.nomismavault.catalog.RiskLevel;
import com.davidantasdev.nomismavault.catalog.internal.AssetRepository;
import com.davidantasdev.nomismavault.marketdata.AssetQuoteDTO;
import com.davidantasdev.nomismavault.marketdata.MarketDataService;
import com.davidantasdev.nomismavault.portfolio.internal.Investment;
import com.davidantasdev.nomismavault.portfolio.internal.InvestmentMapper;
import com.davidantasdev.nomismavault.portfolio.internal.InvestmentRepository;
import com.davidantasdev.nomismavault.portfolio.internal.InvestmentService;
import com.davidantasdev.nomismavault.portfolio.internal.InvestmentWithPnLResponse;
import com.davidantasdev.nomismavault.portfolio.internal.Portfolio;
import com.davidantasdev.nomismavault.portfolio.internal.PortfolioAccessService;
import com.davidantasdev.nomismavault.shared.MarketDataUnavailableException;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InvestmentServiceTest {

  @Mock private InvestmentRepository investmentRepository;

  @Mock private PortfolioAccessService portfolioAccessService;

  @Mock private AssetRepository assetRepository;

  @Mock private InvestmentMapper investmentMapper;

  @Mock private MarketDataService marketDataService;

  @InjectMocks private InvestmentService investmentService;

  @Test
  void getInvestmentWithPnLReturnsCalculatedPositionForPortfolioInvestment() {
    Long portfolioId = 1L;
    Long investmentId = 100L;
    Portfolio portfolio = new Portfolio();

    InvestmentCategory category = new InvestmentCategory("ACOES", "Acoes", RiskLevel.HIGH);
    Asset asset = new Asset("AAPL", "Apple Inc.", category);

    Investment investment = mock(Investment.class);
    when(investment.getId()).thenReturn(investmentId);
    when(investment.getAsset()).thenReturn(asset);
    when(investment.getQuantity()).thenReturn(new BigDecimal("10"));
    when(investment.getAveragePrice()).thenReturn(new BigDecimal("150"));
    when(investment.calculateTotalInvested()).thenReturn(new BigDecimal("1500"));
    when(investment.calculateMarketValue(any())).thenReturn(new BigDecimal("1600"));
    when(investment.calculateProfitLoss(any())).thenReturn(new BigDecimal("100"));
    when(investment.calculateProfitLossPercent(any())).thenReturn(new BigDecimal("6.67"));

    when(portfolioAccessService.getOwnedPortfolio(portfolioId)).thenReturn(portfolio);
    when(investmentRepository.findByIdAndPortfolio(investmentId, portfolio))
        .thenReturn(Optional.of(investment));

    AssetQuoteDTO quote = mock(AssetQuoteDTO.class);
    when(quote.price()).thenReturn(new BigDecimal("160"));
    when(marketDataService.getQuote("AAPL")).thenReturn(quote);

    InvestmentWithPnLResponse response =
        investmentService.getInvestmentWithPnL(portfolioId, investmentId);

    assertNotNull(response);
    assertEquals(investmentId, response.id());
    assertEquals("AAPL", response.assetTicker());
    assertEquals(new BigDecimal("10"), response.quantity());
    assertEquals(new BigDecimal("150"), response.averagePrice());
    assertEquals(new BigDecimal("160"), response.currentPrice());
    assertEquals(new BigDecimal("1500"), response.totalInvested());
    assertEquals(new BigDecimal("1600"), response.marketValue());
    assertEquals(new BigDecimal("100"), response.profitLoss());
    assertEquals(new BigDecimal("6.67"), response.profitLossPercent());
    org.junit.jupiter.api.Assertions.assertFalse(response.usingFallbackPrice());

    verify(portfolioAccessService).getOwnedPortfolio(portfolioId);
    verify(investmentRepository).findByIdAndPortfolio(investmentId, portfolio);
    verify(marketDataService).getQuote("AAPL");
  }

  @Test
  void getInvestmentWithPnLRejectsInvestmentFromAnotherPortfolio() {
    Long portfolioId = 1L;
    Long investmentId = 999L;
    Portfolio portfolio = new Portfolio();

    when(portfolioAccessService.getOwnedPortfolio(portfolioId)).thenReturn(portfolio);
    when(investmentRepository.findByIdAndPortfolio(investmentId, portfolio))
        .thenReturn(Optional.empty());

    ResourceNotFoundException exception =
        assertThrows(
            ResourceNotFoundException.class,
            () -> investmentService.getInvestmentWithPnL(portfolioId, investmentId));

    assertEquals("Posição não encontrada", exception.getMessage());
    verify(investmentRepository).findByIdAndPortfolio(investmentId, portfolio);
    verifyNoInteractions(marketDataService);
  }

  @Test
  void getInvestmentWithPnLUsesStoredPriceWhenMarketDataIsUnavailable() {
    Long portfolioId = 1L;
    Long investmentId = 100L;
    Portfolio portfolio = new Portfolio();
    Asset asset = new Asset();
    asset.setTicker("PETR4");
    asset.setCurrentPrice(new BigDecimal("31.50"));
    Investment investment = mock(Investment.class);
    when(investment.getId()).thenReturn(investmentId);
    when(investment.getAsset()).thenReturn(asset);
    when(investment.getQuantity()).thenReturn(BigDecimal.TEN);
    when(investment.getAveragePrice()).thenReturn(new BigDecimal("30.00"));
    when(investment.calculateTotalInvested()).thenReturn(new BigDecimal("300.00"));
    when(investment.calculateMarketValue(any())).thenReturn(new BigDecimal("315.00"));
    when(investment.calculateProfitLoss(any())).thenReturn(new BigDecimal("15.00"));
    when(investment.calculateProfitLossPercent(any())).thenReturn(new BigDecimal("5.00"));
    when(portfolioAccessService.getOwnedPortfolio(portfolioId)).thenReturn(portfolio);
    when(investmentRepository.findByIdAndPortfolio(investmentId, portfolio))
        .thenReturn(Optional.of(investment));
    when(marketDataService.getQuote("PETR4"))
        .thenThrow(new MarketDataUnavailableException("Market unavailable", null));

    InvestmentWithPnLResponse response =
        investmentService.getInvestmentWithPnL(portfolioId, investmentId);

    assertEquals(new BigDecimal("31.5"), response.currentPrice());
    org.junit.jupiter.api.Assertions.assertTrue(response.usingFallbackPrice());
  }
}
