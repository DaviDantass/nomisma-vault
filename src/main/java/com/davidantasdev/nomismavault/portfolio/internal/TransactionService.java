package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.AssetCatalog;
import com.davidantasdev.nomismavault.shared.BusinessException;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TransactionService {
  private final TransactionRepository transactionRepository;
  private final AssetCatalog assetCatalog;
  private final PositionService positionService;
  private final TransactionMapper transactionMapper;
  private final PortfolioAccessService portfolioAccessService;
  private final FinancialAuditService financialAuditService;
  private final Clock clock;

  public Page<TransactionResponse> findAllByPortfolio(Long portfolioId, Pageable pageable) {
    Portfolio portfolio = portfolioAccessService.getOwnedPortfolio(portfolioId);

    return transactionRepository
        .findAllByPortfolio(portfolio, pageable)
        .map(transactionMapper::toResponse);
  }

  public TransactionResponse findById(Long portfolioId, Long transactionId) {
    Portfolio portfolio = portfolioAccessService.getOwnedPortfolio(portfolioId);

    return transactionMapper.toResponse(findOwned(transactionId, portfolio));
  }

  @Transactional
  public TransactionResponse create(Long portfolioId, TransactionRequest request) {
    if (request.transactionDate().isAfter(LocalDate.now(clock))) {
      throw new BusinessException("A data da transação não pode ser futura");
    }
    Asset asset = assetCatalog.getForTrade(request.assetId());
    Portfolio portfolio = portfolioAccessService.lockOwnedPortfolio(portfolioId);
    if (request.type() == TransactionType.BUY && !asset.isActive()) {
      throw new BusinessException("Ativo desativado não aceita novas compras");
    }

    Transaction transaction = transactionMapper.toEntity(request);
    transaction.setPortfolio(portfolio);
    transaction.setAsset(asset);
    transaction.setTotalAmount(PositionCalculator.netAmount(transaction));

    Transaction saved = transactionRepository.save(transaction);
    positionService.recalculate(portfolio, asset);
    financialAuditService.record("TRANSACTION_CREATED", portfolio, saved);
    return transactionMapper.toResponse(saved);
  }

  @Transactional
  public void delete(Long portfolioId, Long transactionId) {
    Long assetId =
        findOwned(transactionId, portfolioAccessService.getOwnedPortfolio(portfolioId))
            .getAsset()
            .getId();
    assetCatalog.getForTrade(assetId);
    Portfolio portfolio = portfolioAccessService.lockOwnedPortfolio(portfolioId);
    Transaction transaction = findOwned(transactionId, portfolio);

    transactionRepository.delete(transaction);
    positionService.recalculate(portfolio, transaction.getAsset());
    financialAuditService.record("TRANSACTION_DELETED", portfolio, transaction);
  }

  public Page<TransactionResponse> getTransactionsByPeriod(
      Long portfolioId, LocalDate start, LocalDate end, Pageable pageable) {
    portfolioAccessService.getOwnedPortfolio(portfolioId);
    Page<Transaction> transactions =
        transactionRepository.findByPortfolioIdAndTransactionDateBetween(
            portfolioId, start, end, pageable);

    return transactions.map(transactionMapper::toResponse);
  }

  private Transaction findOwned(Long transactionId, Portfolio portfolio) {
    return transactionRepository
        .findByIdAndPortfolio(transactionId, portfolio)
        .orElseThrow(() -> new ResourceNotFoundException("Transação não encontrada"));
  }
}
