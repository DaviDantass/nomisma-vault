package com.davidantasdev.nomismavault.catalog.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.InvestmentCategory;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface AssetRepository extends JpaRepository<Asset, Long> {

  Optional<Asset> findByTicker(String ticker);

  boolean existsByTicker(String ticker);

  boolean existsByCategory(InvestmentCategory category);

  @Transactional
  @Modifying
  @Query("update Asset asset set asset.lastQuoteAttemptAt = :when where asset.id = :id")
  void markQuoteAttempt(Long id, LocalDateTime when);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select asset from Asset asset where asset.id = :id")
  Optional<Asset> findForUpdate(Long id);

  @Lock(LockModeType.PESSIMISTIC_READ)
  @Query("select asset from Asset asset where asset.id = :id")
  Optional<Asset> findForShare(Long id);
}
