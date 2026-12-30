package com.davidantasdev.nomismavault.catalog.internal;

import com.davidantasdev.nomismavault.catalog.RiskLevel;

public record InvestmentCategoryResponse(
    Long id, String name, String description, RiskLevel riskLevel) {}
