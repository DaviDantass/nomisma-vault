package com.davidantasdev.nomismavault.controller;

import com.davidantasdev.nomismavault.dto.response.PageResponse;
import com.davidantasdev.nomismavault.dto.response.PriceHistoryResponse;
import com.davidantasdev.nomismavault.service.PriceHistoryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assets/{assetId}/price-history")
@RequiredArgsConstructor
@Tag(name = "Price History", description = "Preços diários observados dos ativos")
public class PriceHistoryController {

  private final PriceHistoryService priceHistoryService;

  @GetMapping
  public PageResponse<PriceHistoryResponse> find(
      @PathVariable Long assetId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      Pageable pageable) {
    return PageResponse.from(priceHistoryService.find(assetId, from, to, Sorting.allow(pageable)));
  }
}
