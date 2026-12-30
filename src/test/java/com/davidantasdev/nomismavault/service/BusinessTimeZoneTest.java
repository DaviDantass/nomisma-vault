package com.davidantasdev.nomismavault.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.davidantasdev.nomismavault.config.ClockConfig;
import com.davidantasdev.nomismavault.entity.Asset;
import com.davidantasdev.nomismavault.repository.AssetRepository;
import com.davidantasdev.nomismavault.repository.PriceAlertRepository;
import com.davidantasdev.nomismavault.repository.PriceHistoryRepository;
import com.davidantasdev.nomismavault.scheduler.PortfolioSnapshotScheduler;
import com.davidantasdev.nomismavault.scheduler.PriceUpdateScheduler;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;

class BusinessTimeZoneTest {

  @Test
  void aNightInSaoPauloBelongsToThatDayEvenWhenUtcIsAlreadyTomorrow() {
    Clock clock =
        Clock.fixed(Instant.parse("2026-01-10T01:30:00Z"), ZoneId.of(ClockConfig.BUSINESS_ZONE));
    AssetRepository assets = mock();
    PriceHistoryRepository history = mock();
    LocalDate expected = LocalDate.of(2026, 1, 9);
    when(assets.findById(1L)).thenReturn(Optional.of(new Asset()));
    when(history.findByAssetIdAndDate(any(), any())).thenReturn(Optional.empty());

    new PriceRecorder(assets, history, mock(PriceAlertRepository.class), clock)
        .record(1L, BigDecimal.TEN);

    verify(history).findByAssetIdAndDate(1L, expected);
  }

  @Test
  void everyJobDeclaresTheBusinessTimeZone() {
    var jobs =
        Stream.of(PriceUpdateScheduler.class, PortfolioSnapshotScheduler.class)
            .flatMap(type -> Stream.of(type.getDeclaredMethods()))
            .map(method -> method.getAnnotation(Scheduled.class))
            .filter(java.util.Objects::nonNull)
            .toList();

    assertEquals(3, jobs.size());
    jobs.forEach(job -> assertEquals(ClockConfig.BUSINESS_ZONE, job.zone()));
  }
}
