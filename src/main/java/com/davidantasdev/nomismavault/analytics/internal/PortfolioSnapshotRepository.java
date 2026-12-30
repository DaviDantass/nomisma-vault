package com.davidantasdev.nomismavault.analytics.internal;

import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PortfolioSnapshotRepository extends JpaRepository<PortfolioSnapshot, Long> {
  boolean existsByPortfolioIdAndSnapshotDate(Long portfolioId, LocalDate snapshotDate);
}
