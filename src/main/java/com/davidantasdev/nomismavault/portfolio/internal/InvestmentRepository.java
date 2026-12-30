package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InvestmentRepository extends JpaRepository<Investment, Long> {
  boolean existsByAssetId(Long assetId);

  Page<Investment> findAllByPortfolio(Portfolio portfolio, Pageable pageable);

  List<Investment> findAllByPortfolio(Portfolio portfolio);

  Optional<Investment> findByIdAndPortfolio(Long id, Portfolio portfolio);

  Optional<Investment> findByPortfolioAndAsset(Portfolio portfolio, Asset asset);

  @Query(
      "select distinct investment.asset.id from Investment investment where investment.portfolio.archivedAt is null")
  Set<Long> findAssetIdsInActivePortfolios();
}
