package com.davidantasdev.nomismavault.catalog;

import com.davidantasdev.nomismavault.catalog.internal.AssetRepository;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Porta de entrada do catálogo para os demais módulos. */
@Service
@RequiredArgsConstructor
public class AssetCatalog {

  private final AssetRepository assetRepository;
  private final Clock clock;

  public Asset get(Long assetId) {
    return assetRepository
        .findById(assetId)
        .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado"));
  }

  public List<Asset> findAll(Collection<Long> assetIds) {
    return assetRepository.findAllById(assetIds);
  }

  /** Move o ativo para o fim da fila de cotação, com ou sem sucesso. */
  public void markQuoteAttempt(Long assetId) {
    assetRepository.markQuoteAttempt(assetId, LocalDateTime.now(clock));
  }
}
