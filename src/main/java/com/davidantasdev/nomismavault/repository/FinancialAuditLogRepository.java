package com.davidantasdev.nomismavault.repository;

import com.davidantasdev.nomismavault.entity.FinancialAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FinancialAuditLogRepository extends JpaRepository<FinancialAuditLog, Long> {

  Page<FinancialAuditLog> findAllByUserIdOrderByIdDesc(Long userId, Pageable pageable);
}
