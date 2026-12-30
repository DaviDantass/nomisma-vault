package com.davidantasdev.nomismavault.portfolio;

import java.util.List;

/** Totais das carteiras ativas, para os módulos que só leem. */
public interface PortfolioSummaries {

  List<PortfolioSummaryResponse> ofUser(Long userId);

  List<PortfolioSummaryResponse> ofAllUsers();
}
