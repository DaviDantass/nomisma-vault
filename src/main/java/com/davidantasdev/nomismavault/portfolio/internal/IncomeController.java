package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.shared.PageResponse;
import com.davidantasdev.nomismavault.shared.Sorting;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/portfolios/{portfolioId}/incomes")
@RequiredArgsConstructor
@Tag(name = "Income", description = "Dividendos, JCP e rendimentos recebidos")
public class IncomeController {

  private final IncomeService incomeService;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public IncomeResponse create(
      @PathVariable Long portfolioId, @RequestBody @Valid IncomeRequest request) {
    return incomeService.create(portfolioId, request);
  }

  @GetMapping
  public PageResponse<IncomeResponse> findAll(@PathVariable Long portfolioId, Pageable pageable) {
    return PageResponse.from(
        incomeService.findAll(
            portfolioId, Sorting.allow(pageable, "id", "paymentDate", "grossAmount")));
  }

  @GetMapping("/summary")
  public IncomeSummaryResponse summarize(
      @PathVariable Long portfolioId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    return incomeService.summarize(portfolioId, from, to);
  }

  @DeleteMapping("/{incomeId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable Long portfolioId, @PathVariable Long incomeId) {
    incomeService.delete(portfolioId, incomeId);
  }
}
