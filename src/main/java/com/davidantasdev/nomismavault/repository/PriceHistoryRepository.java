package com.davidantasdev.nomismavault.repository;

import com.davidantasdev.nomismavault.entity.PriceHistory;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {

  Page<PriceHistory> findByAssetIdAndDateBetweenOrderByDateDesc(
      Long assetId, LocalDate from, LocalDate to, Pageable pageable);

  Optional<PriceHistory> findByAssetIdAndDate(Long assetId, LocalDate date);
}
