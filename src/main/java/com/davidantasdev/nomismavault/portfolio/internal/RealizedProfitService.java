package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.AssetCatalog;
import com.davidantasdev.nomismavault.catalog.Split;
import com.davidantasdev.nomismavault.portfolio.internal.PositionCalculator.Sale;
import com.davidantasdev.nomismavault.portfolio.internal.RealizedProfitResponse.AssetResult;
import com.davidantasdev.nomismavault.portfolio.internal.RealizedProfitResponse.SaleResult;
import com.davidantasdev.nomismavault.shared.Decimals;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RealizedProfitService {

  private final PortfolioAccessService portfolioAccessService;
  private final TransactionRepository transactionRepository;
  private final AssetCatalog assetCatalog;

  /** The period filters sales only; their cost always comes from the full history. */
  @Transactional(readOnly = true)
  public RealizedProfitResponse find(
      Long portfolioId, LocalDate from, LocalDate to, boolean closedOnly) {
    Portfolio portfolio = portfolioAccessService.getOwnedPortfolio(portfolioId);
    Map<Long, List<Transaction>> histories =
        transactionRepository.findAllWithAsset(portfolio).stream()
            .collect(Collectors.groupingBy(transaction -> transaction.getAsset().getId()));
    Map<Long, List<Split>> splits = assetCatalog.splitsOf(histories.keySet());
    List<AssetResult> assets =
        histories.entrySet().stream()
            .map(
                history ->
                    resultOf(
                        history.getValue(),
                        splits.getOrDefault(history.getKey(), List.of()),
                        from,
                        to))
            .filter(result -> !result.sales().isEmpty())
            .filter(result -> result.closed() || !closedOnly)
            .sorted(Comparator.comparing(AssetResult::ticker))
            .toList();
    return new RealizedProfitResponse(
        sum(assets, AssetResult::proceeds),
        sum(assets, AssetResult::cost),
        sum(assets, AssetResult::profit),
        assets);
  }

  private static AssetResult resultOf(
      List<Transaction> history, List<Split> splits, LocalDate from, LocalDate to) {
    Asset asset = history.getFirst().getAsset();
    List<Sale> sales =
        PositionCalculator.sales(history, splits).stream()
            .filter(sale -> from == null || !sale.transaction().getTransactionDate().isBefore(from))
            .filter(sale -> to == null || !sale.transaction().getTransactionDate().isAfter(to))
            .toList();
    return new AssetResult(
        asset.getId(),
        asset.getTicker(),
        !PositionCalculator.replay(history, splits).isOpen(),
        sum(sales, Sale::proceeds),
        sum(sales, Sale::cost),
        sum(sales, Sale::profit),
        sales.stream().map(RealizedProfitService::toResponse).toList());
  }

  private static SaleResult toResponse(Sale sale) {
    Transaction transaction = sale.transaction();
    return new SaleResult(
        transaction.getId(),
        transaction.getTransactionDate(),
        Decimals.plain(transaction.getQuantity()),
        sale.proceeds(),
        sale.cost(),
        sale.profit());
  }

  private static <T> BigDecimal sum(List<T> items, Function<T, BigDecimal> value) {
    return items.stream().map(value).reduce(BigDecimal.ZERO, BigDecimal::add);
  }
}
