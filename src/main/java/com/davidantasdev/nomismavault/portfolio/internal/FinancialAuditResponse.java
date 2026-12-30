package com.davidantasdev.nomismavault.portfolio.internal;

import java.time.LocalDateTime;

public record FinancialAuditResponse(
    Long id,
    Long portfolioId,
    Long transactionId,
    String action,
    String details,
    LocalDateTime createdAt) {}
