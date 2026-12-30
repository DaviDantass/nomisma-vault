package com.davidantasdev.nomismavault.catalog.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.Split;
import com.davidantasdev.nomismavault.catalog.SplitsChanged;
import com.davidantasdev.nomismavault.shared.BusinessException;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SplitService {

  private final AssetRepository assetRepository;
  private final AssetSplitRepository splitRepository;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  @Transactional(readOnly = true)
  public List<SplitResponse> findAll(Long assetId) {
    if (!assetRepository.existsById(assetId)) {
      throw assetNotFound();
    }
    return splitRepository.findAllByAssetIdInOrderByEffectiveDate(List.of(assetId)).stream()
        .map(SplitResponse::from)
        .toList();
  }

  @Transactional
  public SplitResponse register(Long assetId, SplitRequest request) {
    if (request.effectiveDate().isAfter(LocalDate.now(clock))) {
      throw new BusinessException("Registre o desdobramento a partir da data em que ele vale");
    }
    if (request.oldShares() == request.newShares()) {
      throw new BusinessException("As quantidades antiga e nova devem ser diferentes");
    }
    Asset asset = lock(assetId);
    Split split = new Split(request.effectiveDate(), request.oldShares(), request.newShares());
    AssetSplit saved = splitRepository.saveAndFlush(new AssetSplit(asset, split));
    apply(asset, split);
    return SplitResponse.from(saved);
  }

  @Transactional
  public void remove(Long assetId, Long splitId) {
    Asset asset = lock(assetId);
    AssetSplit split =
        splitRepository
            .findByIdAndAssetId(splitId, assetId)
            .orElseThrow(() -> new ResourceNotFoundException("Desdobramento não encontrado"));
    splitRepository.delete(split);
    splitRepository.flush();
    apply(asset, split.toSplit().inverse());
  }

  private void apply(Asset asset, Split adjustment) {
    if (asset.getCurrentPrice() != null
        && asset.getLastUpdate() != null
        && asset.getLastUpdate().toLocalDate().isBefore(adjustment.effectiveDate())) {
      asset.updateLastKnownPrice(
          adjustment.adjustPrice(asset.getCurrentPrice()), asset.getLastUpdate());
    }
    events.publishEvent(new SplitsChanged(asset.getId(), adjustment));
  }

  private Asset lock(Long assetId) {
    return assetRepository.findForUpdate(assetId).orElseThrow(SplitService::assetNotFound);
  }

  private static ResourceNotFoundException assetNotFound() {
    return new ResourceNotFoundException("Ativo não encontrado");
  }
}
