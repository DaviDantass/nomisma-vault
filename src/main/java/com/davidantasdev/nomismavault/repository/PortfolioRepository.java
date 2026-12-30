package com.davidantasdev.nomismavault.repository;

import com.davidantasdev.nomismavault.entity.Portfolio;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PortfolioRepository extends JpaRepository<Portfolio, Long> {

  Page<Portfolio> findAllByUserId(Long userId, Pageable pageable);

  List<Portfolio> findAllByUserId(Long userId);

  Optional<Portfolio> findByIdAndUserId(Long id, Long userId);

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
      "select portfolio from Portfolio portfolio where portfolio.id = :id and portfolio.user.id = :userId")
  Optional<Portfolio> findOwnedForUpdate(Long id, Long userId);
}
