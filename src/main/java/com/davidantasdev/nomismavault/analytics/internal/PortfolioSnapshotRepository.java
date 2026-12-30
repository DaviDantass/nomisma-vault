package com.davidantasdev.nomismavault.analytics.internal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PortfolioSnapshotRepository extends JpaRepository<PortfolioSnapshot, Long> {

  List<PortfolioSnapshot> findAllByPortfolioIdAndSnapshotDateBetweenOrderBySnapshotDate(
      Long portfolioId, LocalDate from, LocalDate to);

  /** Idempotent, even under concurrent calls. */
  @Modifying
  @Query(
      value =
          """
          insert into portfolio_snapshots
            (portfolio_id, total_invested, current_value, profit_loss, profit_loss_percent,
             snapshot_date)
          values (:portfolioId, :invested, :value, :profit, :profitPercent, :date)
          on conflict (portfolio_id, snapshot_date) do nothing
          """,
      nativeQuery = true)
  int insertIfAbsent(
      Long portfolioId,
      BigDecimal invested,
      BigDecimal value,
      BigDecimal profit,
      BigDecimal profitPercent,
      LocalDate date);
}
