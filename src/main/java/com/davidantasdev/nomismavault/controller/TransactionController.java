package com.davidantasdev.nomismavault.controller;

import com.davidantasdev.nomismavault.dto.request.TransactionRequest;
import com.davidantasdev.nomismavault.dto.response.PageResponse;
import com.davidantasdev.nomismavault.dto.response.TransactionResponse;
import com.davidantasdev.nomismavault.service.TransactionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/portfolios/{portfolioId}/transactions")
@Tag(name = "Transactions", description = "Histórico de compras e vendas de ativos")
public class TransactionController {

  private final TransactionService transactionService;

  public TransactionController(TransactionService transactionService) {
    this.transactionService = transactionService;
  }

  @GetMapping
  public ResponseEntity<PageResponse<TransactionResponse>> findAllTransactionsByPortfolio(
      @PathVariable Long portfolioId, Pageable pageable) {

    return ResponseEntity.ok(
        PageResponse.from(
            transactionService.findAllByPortfolio(
                portfolioId,
                Sorting.allow(
                    pageable,
                    "id",
                    "transactionDate",
                    "quantity",
                    "price",
                    "totalAmount",
                    "createdAt"))));
  }

  @GetMapping("/{transactionId}")
  public ResponseEntity<TransactionResponse> findTransactionById(
      @PathVariable Long portfolioId, @PathVariable Long transactionId) {

    return ResponseEntity.ok(transactionService.findById(portfolioId, transactionId));
  }

  @GetMapping("/period")
  public ResponseEntity<PageResponse<TransactionResponse>> findTransactionsByPeriod(
      @PathVariable Long portfolioId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
      Pageable pageable) {

    return ResponseEntity.ok(
        PageResponse.from(
            transactionService.getTransactionsByPeriod(
                portfolioId,
                start,
                end,
                Sorting.allow(
                    pageable,
                    "id",
                    "transactionDate",
                    "quantity",
                    "price",
                    "totalAmount",
                    "createdAt"))));
  }

  @PostMapping
  public ResponseEntity<TransactionResponse> createTransaction(
      @PathVariable Long portfolioId, @Valid @RequestBody TransactionRequest request) {

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(transactionService.create(portfolioId, request));
  }

  @DeleteMapping("/{transactionId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteTransaction(@PathVariable Long portfolioId, @PathVariable Long transactionId) {

    transactionService.delete(portfolioId, transactionId);
  }
}
