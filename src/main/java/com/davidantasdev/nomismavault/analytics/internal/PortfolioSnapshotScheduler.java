package com.davidantasdev.nomismavault.analytics.internal;

import com.davidantasdev.nomismavault.shared.ClockConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PortfolioSnapshotScheduler {
  private final PortfolioSnapshotService portfolioSnapshotService;

  @Scheduled(cron = "${portfolio.snapshot.cron}", zone = ClockConfig.BUSINESS_ZONE)
  public void captureDailySnapshots() {
    log.info("Capturing daily portfolio snapshots");
    portfolioSnapshotService.captureDailySnapshots();
  }
}
