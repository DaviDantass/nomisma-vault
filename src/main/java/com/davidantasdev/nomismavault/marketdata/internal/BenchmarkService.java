package com.davidantasdev.nomismavault.marketdata.internal;

import com.davidantasdev.nomismavault.marketdata.Benchmarks;
import com.davidantasdev.nomismavault.marketdata.internal.EconomicIndicatorProvider.EconomicObservation;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BenchmarkService implements Benchmarks {

  private final IndexValueRepository indexValueRepository;

  /** The rate published for a day is earned overnight, so the last day does not count. */
  @Override
  public Optional<Accumulated> cdi(LocalDate from, LocalDate to) {
    if (!isCovered(Series.CDI_DAILY, from) || !from.isBefore(to)) {
      return Optional.empty();
    }
    BigDecimal growth = BigDecimal.ONE;
    for (EconomicObservation day :
        indexValueRepository.findBetween(Series.CDI_DAILY, from, to.minusDays(1))) {
      growth = growth.multiply(factor(day), MathContext.DECIMAL64);
    }
    LocalDate last = indexValueRepository.findLastDate(Series.CDI_DAILY).orElseThrow();
    return Optional.of(new Accumulated(growth.subtract(BigDecimal.ONE), earliest(last, to)));
  }

  @Override
  public Optional<Accumulated> ipca(LocalDate from, LocalDate to) {
    LocalDate firstMonth = from.withDayOfMonth(1);
    if (!isCovered(Series.IPCA_MONTHLY, firstMonth) || !from.isBefore(to)) {
      return Optional.empty();
    }
    List<EconomicObservation> months =
        indexValueRepository.findBetween(Series.IPCA_MONTHLY, firstMonth, to);
    if (months.isEmpty()) {
      return Optional.empty();
    }
    double growth = 1;
    for (EconomicObservation month : months) {
      LocalDate start = month.referenceDate();
      LocalDate end = start.plusMonths(1);
      long days = ChronoUnit.DAYS.between(start.isBefore(from) ? from : start, earliest(end, to));
      growth *= Math.pow(factor(month).doubleValue(), (double) days / start.lengthOfMonth());
    }
    LocalDate last = YearMonth.from(months.getLast().referenceDate()).atEndOfMonth();
    return Optional.of(new Accumulated(BigDecimal.valueOf(growth - 1), earliest(last, to)));
  }

  private boolean isCovered(String series, LocalDate date) {
    return indexValueRepository
            .findFirstDate(series)
            .filter(first -> !first.isAfter(date))
            .isPresent()
        && indexValueRepository
            .findLastDate(series)
            .filter(last -> !last.isBefore(date))
            .isPresent();
  }

  private static BigDecimal factor(EconomicObservation observation) {
    return BigDecimal.ONE.add(observation.value().movePointLeft(2));
  }

  private static LocalDate earliest(LocalDate first, LocalDate second) {
    return first.isBefore(second) ? first : second;
  }
}
