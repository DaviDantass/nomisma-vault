package com.davidantasdev.nomismavault.repository;

import com.davidantasdev.nomismavault.entity.Asset;
import com.davidantasdev.nomismavault.entity.InvestmentCategory;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetRepository extends JpaRepository<Asset, Long> {

  Optional<Asset> findByTicker(String ticker);

  boolean existsByTicker(String ticker);

  boolean existsByCategory(InvestmentCategory category);

  List<Asset> findByLastUpdateAfter(LocalDateTime threshold);
}
