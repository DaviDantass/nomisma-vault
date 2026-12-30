package com.davidantasdev.nomismavault.portfolio.internal;

import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/portfolios/{portfolioId}/realized-profit")
@RequiredArgsConstructor
@Tag(name = "Realized profit", description = "Lucro das vendas e posições encerradas")
public class RealizedProfitController {

  private final RealizedProfitService realizedProfitService;

  @GetMapping
  public RealizedProfitResponse find(
      @PathVariable Long portfolioId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(defaultValue = "false") boolean closedOnly) {
    return realizedProfitService.find(portfolioId, from, to, closedOnly);
  }
}
