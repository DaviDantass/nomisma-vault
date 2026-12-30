package com.davidantasdev.nomismavault.marketdata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.davidantasdev.nomismavault.ApiTestSupport;
import com.davidantasdev.nomismavault.marketdata.internal.EconomicIndicatorProvider.EconomicObservation;
import com.davidantasdev.nomismavault.marketdata.internal.IndexImporter;
import com.davidantasdev.nomismavault.marketdata.internal.IndexValueRepository;
import com.davidantasdev.nomismavault.shared.MarketDataUnavailableException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class BenchmarkTest extends ApiTestSupport {

  private static final String CDI = "12";
  private static final String IPCA = "433";

  @Autowired private Benchmarks benchmarks;
  @Autowired private IndexImporter importer;
  @Autowired private IndexValueRepository values;

  @BeforeEach
  @AfterEach
  void clear() {
    jdbcTemplate.update("delete from economic_index_values");
  }

  @Test
  void cdiCompoundsDailyWithoutTheLastDay() {
    values.save(
        CDI,
        List.of(value("2026-01-05", "1"), value("2026-01-06", "2"), value("2026-01-07", "50")));

    var accumulated = benchmarks.cdi(date("2026-01-05"), date("2026-01-07")).orElseThrow();

    // 1.01 x 1.02 - 1
    assertEquals(0.0302, accumulated.ratio().doubleValue(), 1e-12);
    assertEquals(date("2026-01-07"), accumulated.coveredUntil());
  }

  @Test
  void ipcaCompoundsMonthsAndProratesPartialOnes() {
    values.save(
        IPCA,
        List.of(value("2026-01-01", "1"), value("2026-02-01", "2"), value("2026-03-01", "3")));

    var fullMonths = benchmarks.ipca(date("2026-01-01"), date("2026-03-01")).orElseThrow();
    assertEquals(0.0302, fullMonths.ratio().doubleValue(), 1e-12);

    var halfOfFebruary = benchmarks.ipca(date("2026-02-15"), date("2026-03-01")).orElseThrow();
    assertEquals(Math.sqrt(1.02) - 1, halfOfFebruary.ratio().doubleValue(), 1e-12);

    var unpublished = benchmarks.ipca(date("2026-01-01"), date("2026-06-15")).orElseThrow();
    assertEquals(date("2026-03-31"), unpublished.coveredUntil());
  }

  @Test
  void anUncoveredPeriodHasNoBenchmark() {
    values.save(CDI, List.of(value("2026-01-05", "1")));

    assertTrue(benchmarks.cdi(date("2025-12-01"), date("2026-01-10")).isEmpty());
    assertTrue(benchmarks.cdi(date("2026-02-01"), date("2026-02-10")).isEmpty());
    assertTrue(benchmarks.ipca(date("2026-01-01"), date("2026-02-01")).isEmpty());
  }

  @Test
  void importingAgainOnlyAsksForMissingDaysAndNeverDuplicates() {
    when(economicIndicatorProvider.getBetween(eq(CDI), any(), any()))
        .thenReturn(List.of(value("2026-01-05", "1")));
    when(economicIndicatorProvider.getBetween(eq(IPCA), any(), any()))
        .thenThrow(new MarketDataUnavailableException("down", null));

    importer.importMissingValues();
    importer.importMissingValues();

    verify(economicIndicatorProvider).getBetween(CDI, date("2015-01-01"), date("2019-12-31"));
    verify(economicIndicatorProvider).getBetween(eq(CDI), eq(date("2026-01-06")), any());
    assertEquals(
        1,
        jdbcTemplate.queryForObject("select count(*) from economic_index_values", Integer.class));
  }

  @Test
  void aFailedChunkIsResumedLater() {
    when(economicIndicatorProvider.getBetween(eq(CDI), any(), any()))
        .thenReturn(List.of(value("2019-12-31", "1")))
        .thenThrow(new MarketDataUnavailableException("down", null))
        .thenReturn(List.of());

    importer.importMissingValues();
    importer.importMissingValues();

    verify(economicIndicatorProvider, times(2))
        .getBetween(CDI, date("2020-01-01"), date("2024-12-31"));
  }

  private static EconomicObservation value(String date, String percent) {
    return new EconomicObservation(new BigDecimal(percent), date(date));
  }

  private static LocalDate date(String date) {
    return LocalDate.parse(date);
  }
}
