package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update Transaction transaction set transaction.notes = null where transaction.portfolio.id in (select portfolio.id from Portfolio portfolio where portfolio.userId = :userId)")
  void clearNotesOf(Long userId);

  boolean existsByAssetId(Long assetId);

  @Query(
      """
      select distinct transaction.portfolio.id from Transaction transaction
      where transaction.asset.id = :assetId order by transaction.portfolio.id
      """)
  List<Long> findPortfolioIdsByAsset(Long assetId);

  boolean existsByPortfolioAndAsset(Portfolio portfolio, Asset asset);

  Page<Transaction> findAllByPortfolio(Portfolio portfolio, Pageable pageable);

  Optional<Transaction> findByIdAndPortfolio(Long id, Portfolio portfolio);

  @Query(
      """
      select transaction from Transaction transaction join fetch transaction.asset
      where transaction.portfolio = :portfolio
      order by transaction.transactionDate, transaction.id
      """)
  List<Transaction> findAllWithAsset(Portfolio portfolio);

  List<Transaction> findAllByPortfolioAndAsset(Portfolio portfolio, Asset asset);

  @Query(
      "select distinct transaction.asset from Transaction transaction where transaction.portfolio = :portfolio")
  List<Asset> findDistinctAssetsByPortfolio(Portfolio portfolio);

  Page<Transaction> findByPortfolioIdAndTransactionDateBetween(
      Long portfolioId, LocalDate startDate, LocalDate endDate, Pageable pageable);
}
