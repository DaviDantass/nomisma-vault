package com.davidantasdev.nomismavault.alerts.internal;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PriceAlertRepository extends JpaRepository<PriceAlert, Long> {

  void deleteAllByUserId(Long userId);

  boolean existsByAssetId(Long assetId);

  List<PriceAlert> findAllByAssetIdAndIsActiveTrueAndCreatedAtBefore(
      Long assetId, LocalDateTime when);

  long countByUserIdAndIsActiveTrue(Long userId);

  Page<PriceAlert> findAllByUserId(Long userId, Pageable pageable);

  Page<PriceAlert> findAllByUserIdAndIsActiveTrue(Long userId, Pageable pageable);

  /** A single conditional update makes each alert fire once, even with concurrent runs. */
  @Modifying(flushAutomatically = true)
  @Query(
      """
      update PriceAlert alert
      set alert.isActive = false, alert.triggeredAt = :when
      where alert.asset.id = :assetId
        and alert.isActive = true
        and ((alert.condition = com.davidantasdev.nomismavault.alerts.internal.AlertCondition.ABOVE
              and alert.targetPrice <= :price)
          or (alert.condition = com.davidantasdev.nomismavault.alerts.internal.AlertCondition.BELOW
              and alert.targetPrice >= :price))
      """)
  int triggerReached(Long assetId, BigDecimal price, LocalDateTime when);

  Optional<PriceAlert> findByIdAndUserId(Long id, Long userId);

  @Query("select distinct alert.asset.id from PriceAlert alert where alert.isActive = true")
  Set<Long> findAssetIdsWithActiveAlerts();
}
