package com.davidantasdev.nomismavault.service;

import com.davidantasdev.nomismavault.dto.response.PriceHistoryResponse;
import com.davidantasdev.nomismavault.entity.PriceHistory;
import com.davidantasdev.nomismavault.exception.ResourceNotFoundException;
import com.davidantasdev.nomismavault.mapper.PriceHistoryMapper;
import com.davidantasdev.nomismavault.repository.AssetRepository;
import com.davidantasdev.nomismavault.repository.PriceHistoryRepository;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PriceHistoryService {

  private final PriceHistoryRepository priceHistoryRepository;
  private final AssetRepository assetRepository;
  private final PriceHistoryMapper priceHistoryMapper;

  public List<PriceHistoryResponse> findByAssetId(Long assetId) {
    if (!assetRepository.existsById(assetId)) {
      throw new ResourceNotFoundException("Ativo não encontrado");
    }
    return priceHistoryMapper.toResponseList(
        priceHistoryRepository.findByAssetIdOrderByDateDesc(assetId));
  }

  public List<PriceHistoryResponse> findByAssetIdAndDateRange(
      Long assetId, LocalDate startDate, LocalDate endDate) {
    if (!assetRepository.existsById(assetId)) {
      throw new ResourceNotFoundException("Ativo não encontrado");
    }
    return priceHistoryMapper.toResponseList(
        priceHistoryRepository.findByAssetIdAndDateBetweenOrderByDateAsc(
            assetId, startDate, endDate));
  }

  public PriceHistoryResponse findLatestByAssetId(Long assetId) {
    if (!assetRepository.existsById(assetId)) {
      throw new ResourceNotFoundException("Ativo não encontrado");
    }
    PriceHistory priceHistory =
        priceHistoryRepository
            .findTopByAssetIdOrderByDateDesc(assetId)
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        "Nenhum histórico de preço encontrado para este ativo"));
    return priceHistoryMapper.toResponse(priceHistory);
  }
}
