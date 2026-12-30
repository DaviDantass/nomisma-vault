package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.AssetCatalog;
import com.davidantasdev.nomismavault.portfolio.internal.IncomeSummaryResponse.AssetTotal;
import com.davidantasdev.nomismavault.portfolio.internal.IncomeSummaryResponse.MonthTotal;
import com.davidantasdev.nomismavault.shared.BusinessException;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class IncomeService {

  private static final LocalDate BEGINNING = LocalDate.of(1900, 1, 1);

  private final IncomeRepository incomeRepository;
  private final PortfolioAccessService portfolioAccessService;
  private final TransactionRepository transactionRepository;
  private final AssetCatalog assetCatalog;
  private final FinancialAuditService financialAuditService;
  private final Clock clock;

  @Transactional
  public IncomeResponse create(Long portfolioId, IncomeRequest request) {
    if (request.paymentDate().isAfter(LocalDate.now(clock))) {
      throw new BusinessException("A data de pagamento não pode ser futura");
    }
    if (request.taxWithheld() != null
        && request.taxWithheld().compareTo(request.grossAmount()) > 0) {
      throw new BusinessException("O imposto não pode superar o valor bruto");
    }
    Portfolio portfolio = portfolioAccessService.lockOwnedPortfolio(portfolioId);
    Asset asset = assetCatalog.get(request.assetId());
    if (!transactionRepository.existsByPortfolioAndAsset(portfolio, asset)) {
      throw new BusinessException("A carteira nunca teve este ativo");
    }
    Income saved = incomeRepository.save(new Income(portfolio, asset, request));
    financialAuditService.record("INCOME_CREATED", portfolio);
    return IncomeResponse.from(saved);
  }

  @Transactional
  public void delete(Long portfolioId, Long incomeId) {
    Portfolio portfolio = portfolioAccessService.lockOwnedPortfolio(portfolioId);
    incomeRepository.delete(
        incomeRepository
            .findByIdAndPortfolio(incomeId, portfolio)
            .orElseThrow(() -> new ResourceNotFoundException("Provento não encontrado")));
    financialAuditService.record("INCOME_DELETED", portfolio);
  }

  @Transactional(readOnly = true)
  public Page<IncomeResponse> findAll(Long portfolioId, Pageable pageable) {
    return incomeRepository
        .findAllByPortfolio(portfolioAccessService.getOwnedPortfolio(portfolioId), pageable)
        .map(IncomeResponse::from);
  }

  @Transactional(readOnly = true)
  public IncomeSummaryResponse summarize(Long portfolioId, LocalDate from, LocalDate to) {
    List<Income> incomes =
        incomeRepository.findAllByPortfolioAndPaymentDateBetween(
            portfolioAccessService.getOwnedPortfolio(portfolioId),
            from == null ? BEGINNING : from,
            to == null ? LocalDate.now(clock) : to);
    var byMonth =
        incomes.stream()
            .collect(
                Collectors.groupingBy(
                    income -> YearMonth.from(income.getPaymentDate()),
                    TreeMap::new,
                    Collectors.toList()));
    var byAsset =
        incomes.stream().collect(Collectors.groupingBy(income -> income.getAsset().getId()));
    return new IncomeSummaryResponse(
        sum(incomes, Income::getGrossAmount),
        sum(incomes, Income::getTaxWithheld),
        sum(incomes, Income::getNetAmount),
        byMonth.entrySet().stream()
            .map(
                month ->
                    new MonthTotal(month.getKey(), sum(month.getValue(), Income::getNetAmount)))
            .toList(),
        byAsset.values().stream()
            .map(
                group -> {
                  Asset asset = group.getFirst().getAsset();
                  return new AssetTotal(
                      asset.getId(), asset.getTicker(), sum(group, Income::getNetAmount));
                })
            .sorted(Comparator.comparing(AssetTotal::ticker))
            .toList());
  }

  private static BigDecimal sum(Collection<Income> incomes, Function<Income, BigDecimal> amount) {
    return incomes.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
  }
}
