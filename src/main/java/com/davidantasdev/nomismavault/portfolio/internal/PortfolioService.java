package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.portfolio.PortfolioSummaries;
import com.davidantasdev.nomismavault.portfolio.PortfolioSummaryResponse;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PortfolioService implements PortfolioSummaries {

  private final PortfolioRepository portfolioRepository;
  private final InvestmentRepository investmentRepository;
  private final PortfolioMapper portfolioMapper;
  private final FinancialAuditService financialAuditService;
  private final Clock clock;

  public Page<PortfolioResponse> findAllByUser(Long userId, Pageable pageable) {
    return portfolioRepository
        .findActiveByUserId(userId, pageable)
        .map(portfolioMapper::toResponse);
  }

  public PortfolioResponse findById(Long userId, Long portfolioId) {
    Portfolio portfolio = findOwned(userId, portfolioId);

    return portfolioMapper.toResponse(portfolio);
  }

  @Transactional(readOnly = true)
  public PortfolioSummaryResponse getSummary(Long userId, Long portfolioId) {
    return summarize(findOwned(userId, portfolioId));
  }

  @Override
  @Transactional(readOnly = true)
  public List<PortfolioSummaryResponse> ofUser(Long userId) {
    return portfolioRepository.findAllActiveByUserId(userId).stream().map(this::summarize).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<PortfolioSummaryResponse> ofAllUsers() {
    return portfolioRepository.findAllActive().stream().map(this::summarize).toList();
  }

  private PortfolioSummaryResponse summarize(Portfolio portfolio) {
    List<Investment> investments = investmentRepository.findAllByPortfolio(portfolio);

    BigDecimal totalInvested = BigDecimal.ZERO;
    BigDecimal currentValue = BigDecimal.ZERO;

    for (Investment investment : investments) {
      BigDecimal currentPrice = investment.getAsset().getCurrentPrice();
      if (currentPrice == null || currentPrice.compareTo(BigDecimal.ZERO) <= 0) {
        currentPrice = investment.getAveragePrice();
      }

      totalInvested = totalInvested.add(investment.calculateTotalInvested());
      currentValue = currentValue.add(investment.calculateMarketValue(currentPrice));
    }

    BigDecimal profitLoss = currentValue.subtract(totalInvested);
    BigDecimal profitLossPercent = BigDecimal.ZERO;
    if (totalInvested.compareTo(BigDecimal.ZERO) > 0) {
      profitLossPercent =
          profitLoss.divide(totalInvested, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
    }

    return new PortfolioSummaryResponse(
        portfolio.getId(),
        portfolio.getName(),
        investments.size(),
        totalInvested,
        currentValue,
        profitLoss,
        profitLossPercent);
  }

  @Transactional
  public PortfolioResponse createPortfolio(PortfolioRequest request, Long userId) {
    Portfolio portfolio = portfolioMapper.toEntity(request);
    portfolio.setUserId(userId);

    return portfolioMapper.toResponse(portfolioRepository.save(portfolio));
  }

  @Transactional
  public PortfolioResponse updatePortfolio(
      Long userId, Long portfolioId, PortfolioRequest request) {
    Portfolio portfolio = lockOwned(userId, portfolioId);

    portfolioMapper.updateEntityFromRequest(request, portfolio);

    return portfolioMapper.toResponse(portfolio);
  }

  /** Arquiva a carteira. A trava espera compras e vendas em andamento terminarem. */
  @Transactional
  public void archive(Long userId, Long portfolioId) {
    Portfolio portfolio = lockOwned(userId, portfolioId);
    portfolio.archive(LocalDateTime.now(clock));
    financialAuditService.record("PORTFOLIO_ARCHIVED", portfolio);
  }

  private Portfolio findOwned(Long userId, Long portfolioId) {
    return portfolioRepository
        .findActiveByIdAndUserId(portfolioId, userId)
        .orElseThrow(() -> new ResourceNotFoundException("Carteira não encontrada"));
  }

  /** Toda alteração passa pela trava; sem ela, renomear poderia desfazer um arquivamento. */
  private Portfolio lockOwned(Long userId, Long portfolioId) {
    return portfolioRepository
        .findActiveOwnedForUpdate(portfolioId, userId)
        .orElseThrow(() -> new ResourceNotFoundException("Carteira não encontrada"));
  }
}
