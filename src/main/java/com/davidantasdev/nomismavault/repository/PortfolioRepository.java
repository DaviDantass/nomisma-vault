package com.davidantasdev.nomismavault.repository;

import com.davidantasdev.nomismavault.entity.Portfolio;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PortfolioRepository extends JpaRepository<Portfolio, Long> {

  Page<Portfolio> findAllByUserId(Long userId, Pageable pageable);

  List<Portfolio> findAllByUserId(Long userId);

  Optional<Portfolio> findByIdAndUserId(Long id, Long userId);
}
