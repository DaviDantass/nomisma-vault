package com.davidantasdev.nomismavault.portfolio.internal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncomeRepository extends JpaRepository<Income, Long> {

  @EntityGraph(attributePaths = "asset")
  Page<Income> findAllByPortfolio(Portfolio portfolio, Pageable pageable);

  @EntityGraph(attributePaths = "asset")
  List<Income> findAllByPortfolioAndPaymentDateBetween(
      Portfolio portfolio, LocalDate from, LocalDate to);

  Optional<Income> findByIdAndPortfolio(Long id, Portfolio portfolio);

  boolean existsByAssetId(Long assetId);
}
