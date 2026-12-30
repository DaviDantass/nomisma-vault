package com.davidantasdev.nomismavault.analytics.internal;

import com.davidantasdev.nomismavault.analytics.internal.PerformanceResponse.Benchmark;
import com.davidantasdev.nomismavault.analytics.internal.Returns.CashFlow;
import com.davidantasdev.nomismavault.catalog.AssetCatalog;
import com.davidantasdev.nomismavault.marketdata.Benchmarks;
import com.davidantasdev.nomismavault.marketdata.Benchmarks.Accumulated;
import com.davidantasdev.nomismavault.portfolio.Movement;
import com.davidantasdev.nomismavault.portfolio.Movement.Kind;
import com.davidantasdev.nomismavault.portfolio.PortfolioMovements;
import com.davidantasdev.nomismavault.shared.BusinessException;
import com.davidantasdev.nomismavault.shared.Decimals;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PerformanceService {

  private final PortfolioMovements portfolioMovements;
  private final AssetCatalog assetCatalog;
  private final PortfolioSnapshotRepository snapshotRepository;
  private final Benchmarks benchmarks;
  private final Clock clock;

  /**
   * @param requestedFrom defaults to the first movement
   * @param requestedTo defaults to today
   */
  @Transactional(readOnly = true)
  public PerformanceResponse measure(
      Long portfolioId, LocalDate requestedFrom, LocalDate requestedTo) {
    LocalDate today = LocalDate.now(clock);
    LocalDate to = requestedTo == null || requestedTo.isAfter(today) ? today : requestedTo;
    List<Movement> movements = portfolioMovements.until(portfolioId, to);
    LocalDate first = movements.isEmpty() ? to : movements.getFirst().date();
    LocalDate from = requestedFrom == null || requestedFrom.isBefore(first) ? first : requestedFrom;
    if (from.isAfter(to)) {
      throw new BusinessException("A data inicial deve ser anterior à final");
    }

    Set<Long> assetIds = movements.stream().map(Movement::assetId).collect(Collectors.toSet());
    Valuation valuation =
        new Valuation(
            movements, assetCatalog.splitsOf(assetIds), assetCatalog.observedPrices(assetIds, to));
    Map<LocalDate, BigDecimal> cache = new HashMap<>();
    Function<LocalDate, BigDecimal> valueAt = date -> cache.computeIfAbsent(date, valuation::at);

    BigDecimal startValue = Decimals.money(valueAt.apply(from.minusDays(1)));
    BigDecimal endValue = Decimals.money(valueAt.apply(to));
    List<Movement> inPeriod =
        movements.stream().filter(movement -> !movement.date().isBefore(from)).toList();
    BigDecimal invested = total(inPeriod, movement -> movement.kind() == Kind.BUY);
    BigDecimal received = total(inPeriod, movement -> movement.kind() != Kind.BUY);
    OptionalDouble annual =
        Returns.annualInternalRate(cashFlows(inPeriod, from, to, startValue, endValue));

    Optional<BigDecimal> timeWeighted = Returns.timeWeighted(inPeriod, valueAt, from, to);
    Optional<Accumulated> ipca = benchmarks.ipca(from, to);

    return new PerformanceResponse(
        from,
        to,
        startValue,
        endValue,
        invested,
        received,
        endValue.add(received).subtract(invested).subtract(startValue),
        timeWeighted.map(PerformanceService::percent).orElse(null),
        annual.isPresent() ? percent(BigDecimal.valueOf(annual.getAsDouble())) : null,
        annual.isPresent()
            ? null
            : "O período é curto demais ou nenhuma taxa anual equilibra os valores investidos e recebidos",
        valuation.estimatedTickers(),
        benchmarks.cdi(from, to).map(PerformanceService::toResponse).orElse(null),
        ipca.map(PerformanceService::toResponse).orElse(null),
        ipca.flatMap(
                inflation ->
                    Returns.timeWeighted(inPeriod, valueAt, from, inflation.coveredUntil())
                        .map(nominal -> realReturn(nominal, inflation.ratio())))
            .orElse(null));
  }

  @Transactional(readOnly = true)
  public List<EvolutionPoint> evolution(Long portfolioId, LocalDate from, LocalDate to) {
    LocalDate end = to == null ? LocalDate.now(clock) : to;
    LocalDate start = from == null ? end.minusYears(1) : from;
    portfolioMovements.until(portfolioId, end);
    return snapshotRepository
        .findAllByPortfolioIdAndSnapshotDateBetweenOrderBySnapshotDate(portfolioId, start, end)
        .stream()
        .map(
            snapshot ->
                new EvolutionPoint(
                    snapshot.getSnapshotDate(),
                    snapshot.getTotalInvested(),
                    snapshot.getCurrentValue(),
                    snapshot.getProfitLoss()))
        .toList();
  }

  private static List<CashFlow> cashFlows(
      List<Movement> movements,
      LocalDate from,
      LocalDate to,
      BigDecimal startValue,
      BigDecimal endValue) {
    List<CashFlow> flows = new ArrayList<>();
    flows.add(new CashFlow(from, startValue.negate()));
    for (Movement movement : movements) {
      flows.add(
          new CashFlow(
              movement.date(),
              movement.kind() == Kind.BUY ? movement.amount().negate() : movement.amount()));
    }
    flows.add(new CashFlow(to, endValue));
    return flows;
  }

  private static BigDecimal total(List<Movement> movements, Predicate<Movement> filter) {
    return Decimals.money(
        movements.stream()
            .filter(filter)
            .map(Movement::amount)
            .reduce(BigDecimal.ZERO, BigDecimal::add));
  }

  private static Benchmark toResponse(Accumulated accumulated) {
    return new Benchmark(percent(accumulated.ratio()), accumulated.coveredUntil());
  }

  private static BigDecimal realReturn(BigDecimal nominal, BigDecimal inflation) {
    return percent(
        nominal
            .add(BigDecimal.ONE)
            .divide(inflation.add(BigDecimal.ONE), MathContext.DECIMAL64)
            .subtract(BigDecimal.ONE));
  }

  private static BigDecimal percent(BigDecimal ratio) {
    return ratio.movePointRight(2).setScale(2, RoundingMode.HALF_UP);
  }
}
