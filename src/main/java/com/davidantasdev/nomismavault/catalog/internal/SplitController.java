package com.davidantasdev.nomismavault.catalog.internal;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/assets/{assetId}/splits")
@RequiredArgsConstructor
@Tag(name = "Splits", description = "Desdobramentos e grupamentos; alterações exigem ADMIN")
public class SplitController {

  private final SplitService splitService;

  @GetMapping
  public List<SplitResponse> findAll(@PathVariable Long assetId) {
    return splitService.findAll(assetId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public SplitResponse register(
      @PathVariable Long assetId, @RequestBody @Valid SplitRequest request) {
    return splitService.register(assetId, request);
  }

  @DeleteMapping("/{splitId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void remove(@PathVariable Long assetId, @PathVariable Long splitId) {
    splitService.remove(assetId, splitId);
  }
}
