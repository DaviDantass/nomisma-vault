package com.davidantasdev.nomismavault.repository;

import com.davidantasdev.nomismavault.entity.Asset;
import com.davidantasdev.nomismavault.entity.Portfolio;
import com.davidantasdev.nomismavault.entity.Transaction;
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
      "update Transaction transaction set transaction.notes = null where transaction.portfolio.id in (select portfolio.id from Portfolio portfolio where portfolio.user.id = :userId)")
  void clearNotesOf(Long userId);

  boolean existsByAsset(Asset asset);

  Page<Transaction> findAllByPortfolio(Portfolio portfolio, Pageable pageable);

  Optional<Transaction> findByIdAndPortfolio(Long id, Portfolio portfolio);

  List<Transaction> findAllByPortfolioAndAsset(Portfolio portfolio, Asset asset);

  @Query(
      "select distinct transaction.asset from Transaction transaction where transaction.portfolio = :portfolio")
  List<Asset> findDistinctAssetsByPortfolio(Portfolio portfolio);

  Page<Transaction> findByPortfolioIdAndTransactionDateBetween(
      Long portfolioId, LocalDate startDate, LocalDate endDate, Pageable pageable);
}
