package com.davidantasdev.nomismavault.controller;

import com.davidantasdev.nomismavault.dto.response.InvestmentResponse;
import com.davidantasdev.nomismavault.dto.response.InvestmentWithPnLResponse;
import com.davidantasdev.nomismavault.dto.response.PageResponse;
import com.davidantasdev.nomismavault.service.InvestmentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/portfolios/{portfolioId}/investments")
@Tag(name = "Investments", description = "Gestão de investimentos e cálculo de P&L em tempo real")
public class InvestmentController {

  private final InvestmentService investmentService;

  public InvestmentController(InvestmentService investmentService) {
    this.investmentService = investmentService;
  }

  @GetMapping
  public ResponseEntity<PageResponse<InvestmentResponse>> findAllInvestmentsByPortfolio(
      @PathVariable Long portfolioId, Pageable pageable) {
    return ResponseEntity.ok(
        PageResponse.from(
            investmentService.findAllByPortfolio(
                portfolioId,
                Sorting.allow(pageable, "id", "quantity", "averagePrice", "purchaseDate"))));
  }

  @GetMapping("/{investmentId}/pnl")
  public ResponseEntity<InvestmentWithPnLResponse> getInvestmentPnL(
      @PathVariable Long portfolioId, @PathVariable Long investmentId) {
    return ResponseEntity.ok(investmentService.getInvestmentWithPnL(portfolioId, investmentId));
  }

  @GetMapping("/{investmentId}")
  public ResponseEntity<InvestmentResponse> findInvestmentById(
      @PathVariable Long portfolioId, @PathVariable Long investmentId) {
    return ResponseEntity.ok(investmentService.findById(portfolioId, investmentId));
  }
}
