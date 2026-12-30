package com.davidantasdev.nomismavault.controller;

import com.davidantasdev.nomismavault.dto.response.PriceHistoryResponse;
import com.davidantasdev.nomismavault.service.PriceHistoryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/price-history")
@RequiredArgsConstructor
@Tag(name = "Price History", description = "Histórico de cotações dos ativos")
public class PriceHistoryController {

  private final PriceHistoryService priceHistoryService;

  @GetMapping("/asset/{assetId}")
  public ResponseEntity<List<PriceHistoryResponse>> findByAssetId(@PathVariable Long assetId) {
    return ResponseEntity.ok(priceHistoryService.findByAssetId(assetId));
  }

  @GetMapping("/asset/{assetId}/range")
  public ResponseEntity<List<PriceHistoryResponse>> findByAssetIdAndDateRange(
      @PathVariable Long assetId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
    return ResponseEntity.ok(
        priceHistoryService.findByAssetIdAndDateRange(assetId, startDate, endDate));
  }

  @GetMapping("/asset/{assetId}/latest")
  public ResponseEntity<PriceHistoryResponse> findLatestByAssetId(@PathVariable Long assetId) {
    return ResponseEntity.ok(priceHistoryService.findLatestByAssetId(assetId));
  }
}
