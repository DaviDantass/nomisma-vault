package com.davidantasdev.nomismavault.service;

import com.davidantasdev.nomismavault.dto.response.PriceHistoryResponse;
import com.davidantasdev.nomismavault.exception.ResourceNotFoundException;
import com.davidantasdev.nomismavault.mapper.PriceHistoryMapper;
import com.davidantasdev.nomismavault.repository.AssetRepository;
import com.davidantasdev.nomismavault.repository.PriceHistoryRepository;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PriceHistoryService {

  private static final LocalDate BEGINNING = LocalDate.of(1900, 1, 1);

  private final PriceHistoryRepository priceHistoryRepository;
  private final AssetRepository assetRepository;
  private final PriceHistoryMapper priceHistoryMapper;
  private final Clock clock;

  /** Preços observados pelo sistema, do mais recente ao mais antigo; não é uma série oficial. */
  @Transactional(readOnly = true)
  public Page<PriceHistoryResponse> find(
      Long assetId, LocalDate from, LocalDate to, Pageable pageable) {
    if (!assetRepository.existsById(assetId)) {
      throw new ResourceNotFoundException("Ativo não encontrado");
    }
    return priceHistoryRepository
        .findByAssetIdAndDateBetweenOrderByDateDesc(
            assetId,
            from == null ? BEGINNING : from,
            to == null ? LocalDate.now(clock) : to,
            pageable)
        .map(priceHistoryMapper::toResponse);
  }
}
