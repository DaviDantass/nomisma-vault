package com.davidantasdev.nomismavault.service;

import com.davidantasdev.nomismavault.dto.response.FinancialAuditResponse;
import com.davidantasdev.nomismavault.entity.FinancialAuditLog;
import com.davidantasdev.nomismavault.entity.Portfolio;
import com.davidantasdev.nomismavault.entity.Transaction;
import com.davidantasdev.nomismavault.repository.FinancialAuditLogRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FinancialAuditService {
  private final FinancialAuditLogRepository repository;
  private final Clock clock;

  @Transactional(readOnly = true)
  public Page<FinancialAuditResponse> findAllByUser(Long userId, Pageable pageable) {
    return repository
        .findAllByUserIdOrderByIdDesc(userId, pageable)
        .map(
            log ->
                new FinancialAuditResponse(
                    log.getId(),
                    log.getPortfolioId(),
                    log.getTransactionId(),
                    log.getAction(),
                    log.getDetails(),
                    log.getCreatedAt()));
  }

  public void record(String action, Portfolio portfolio) {
    repository.save(
        new FinancialAuditLog(
            portfolio.getUser().getId(),
            portfolio.getId(),
            null,
            action,
            null,
            LocalDateTime.now(clock)));
  }

  public void record(String action, Portfolio portfolio, Transaction transaction) {
    String details =
        transaction.getType()
            + " "
            + transaction.getQuantity()
            + " "
            + transaction.getAsset().getTicker();
    repository.save(
        new FinancialAuditLog(
            portfolio.getUser().getId(),
            portfolio.getId(),
            transaction.getId(),
            action,
            details,
            LocalDateTime.now(clock)));
  }
}
