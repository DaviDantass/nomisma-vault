package com.davidantasdev.nomismavault.portfolio;

import java.util.List;

public interface PortfolioSummaries {

  List<PortfolioSummaryResponse> ofUser(Long userId);

  List<PortfolioSummaryResponse> ofAllUsers();
}
