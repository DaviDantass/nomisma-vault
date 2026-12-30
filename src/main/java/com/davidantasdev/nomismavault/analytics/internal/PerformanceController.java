package com.davidantasdev.nomismavault.analytics.internal;

import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/portfolios/{portfolioId}")
@RequiredArgsConstructor
@Tag(name = "Performance", description = "Rentabilidade e evolução da carteira")
public class PerformanceController {

  private final PerformanceService performanceService;

  @GetMapping("/performance")
  public PerformanceResponse performance(
      @PathVariable Long portfolioId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    return performanceService.measure(portfolioId, from, to);
  }

  @GetMapping("/evolution")
  public List<EvolutionPoint> evolution(
      @PathVariable Long portfolioId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    return performanceService.evolution(portfolioId, from, to);
  }
}
