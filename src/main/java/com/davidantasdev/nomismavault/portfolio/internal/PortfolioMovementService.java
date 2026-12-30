package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.portfolio.Movement;
import com.davidantasdev.nomismavault.portfolio.PortfolioMovements;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class PortfolioMovementService implements PortfolioMovements {

  private static final LocalDate BEGINNING = LocalDate.of(1900, 1, 1);

  private final PortfolioAccessService portfolioAccessService;
  private final TransactionRepository transactionRepository;
  private final IncomeRepository incomeRepository;

  @Override
  @Transactional(readOnly = true)
  public List<Movement> until(Long portfolioId, LocalDate date) {
    Portfolio portfolio = portfolioAccessService.getOwnedPortfolio(portfolioId);
    Stream<Movement> trades =
        transactionRepository.findAllWithAsset(portfolio).stream()
            .filter(transaction -> !transaction.getTransactionDate().isAfter(date))
            .map(PortfolioMovementService::toMovement);
    Stream<Movement> incomes =
        incomeRepository
            .findAllByPortfolioAndPaymentDateBetween(portfolio, BEGINNING, date)
            .stream()
            .map(PortfolioMovementService::toMovement);
    return Stream.concat(trades, incomes).sorted(Comparator.comparing(Movement::date)).toList();
  }

  private static Movement toMovement(Transaction transaction) {
    return new Movement(
        transaction.getAsset().getId(),
        transaction.getAsset().getTicker(),
        transaction.getTransactionDate(),
        transaction.getType() == TransactionType.BUY ? Movement.Kind.BUY : Movement.Kind.SELL,
        transaction.getQuantity(),
        transaction.getPrice(),
        transaction.getTotalAmount());
  }

  private static Movement toMovement(Income income) {
    return new Movement(
        income.getAsset().getId(),
        income.getAsset().getTicker(),
        income.getPaymentDate(),
        Movement.Kind.INCOME,
        BigDecimal.ZERO,
        null,
        income.getNetAmount());
  }
}
