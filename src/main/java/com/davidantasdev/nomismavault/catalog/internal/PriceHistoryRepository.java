package com.davidantasdev.nomismavault.catalog.internal;

import com.davidantasdev.nomismavault.catalog.ObservedPrice;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {

  Page<PriceHistory> findByAssetIdAndDateBetweenOrderByDateDesc(
      Long assetId, LocalDate from, LocalDate to, Pageable pageable);

  @Query(
      """
      select new com.davidantasdev.nomismavault.catalog.ObservedPrice(
        history.asset.id, history.date, history.price)
      from PriceHistory history
      where history.asset.id in :assetIds and history.date <= :until
      """)
  List<ObservedPrice> findObservedPrices(Collection<Long> assetIds, LocalDate until);

  Optional<PriceHistory> findByAssetIdAndDate(Long assetId, LocalDate date);
}
