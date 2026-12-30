package com.davidantasdev.nomismavault.repository;

import com.davidantasdev.nomismavault.entity.Portfolio;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** As consultas "Active" ignoram carteiras arquivadas; use-as em tudo que o usuário acessa. */
public interface PortfolioRepository extends JpaRepository<Portfolio, Long> {

  @Query(
      "select portfolio from Portfolio portfolio where portfolio.user.id = :userId and portfolio.archivedAt is null")
  Page<Portfolio> findActiveByUserId(Long userId, Pageable pageable);

  @Query(
      "select portfolio from Portfolio portfolio where portfolio.user.id = :userId and portfolio.archivedAt is null order by portfolio.id")
  List<Portfolio> findAllActiveByUserId(Long userId);

  @Query("select portfolio from Portfolio portfolio where portfolio.archivedAt is null")
  List<Portfolio> findAllActive();

  @Query(
      "select portfolio from Portfolio portfolio where portfolio.id = :id and portfolio.user.id = :userId and portfolio.archivedAt is null")
  Optional<Portfolio> findActiveByIdAndUserId(Long id, Long userId);

  @Query("select portfolio.id from Portfolio portfolio order by portfolio.id")
  List<Long> findAllIds();

  /**
   * Trava a carteira até o fim da transação. A posição não serve de trava porque ainda não existe
   * na primeira compra.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select portfolio from Portfolio portfolio where portfolio.id = :id")
  Optional<Portfolio> findByIdForUpdate(Long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      "select portfolio from Portfolio portfolio where portfolio.id = :id and portfolio.user.id = :userId and portfolio.archivedAt is null")
  Optional<Portfolio> findActiveOwnedForUpdate(Long id, Long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update Portfolio portfolio set portfolio.archivedAt = coalesce(portfolio.archivedAt, :when), portfolio.name = 'Carteira arquivada', portfolio.description = null where portfolio.user.id = :userId")
  void archiveAndAnonymizeAllOf(Long userId, LocalDateTime when);
}
