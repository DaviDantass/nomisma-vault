package com.davidantasdev.nomismavault.marketdata.internal;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class IndexImporter {

  /** The provider rejects daily series queries longer than ten years. */
  private static final int MAX_YEARS_PER_QUERY = 5;

  private final EconomicIndicatorProvider provider;
  private final IndexValueRepository indexValueRepository;
  private final LocalDate start;
  private final Clock clock;

  public IndexImporter(
      EconomicIndicatorProvider provider,
      IndexValueRepository indexValueRepository,
      @Value("${market-data.indexes.start}") LocalDate start,
      Clock clock) {
    this.provider = provider;
    this.indexValueRepository = indexValueRepository;
    this.start = start;
    this.clock = clock;
  }

  @Scheduled(
      initialDelayString = "${market-data.indexes.initial-delay}",
      fixedDelayString = "${market-data.indexes.interval}")
  public void importMissingValues() {
    for (String series : List.of(Series.CDI_DAILY, Series.IPCA_MONTHLY)) {
      try {
        importSeries(series);
      } catch (RuntimeException exception) {
        log.error("Failed to import series {}: {}", series, exception.getMessage());
      }
    }
  }

  private void importSeries(String series) {
    LocalDate today = LocalDate.now(clock);
    LocalDate from =
        indexValueRepository.findLastDate(series).map(last -> last.plusDays(1)).orElse(start);
    while (!from.isAfter(today)) {
      LocalDate next = from.plusYears(MAX_YEARS_PER_QUERY);
      LocalDate to = next.isAfter(today) ? today : next.minusDays(1);
      indexValueRepository.save(series, provider.getBetween(series, from, to));
      from = next;
    }
  }
}
