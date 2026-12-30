package com.davidantasdev.nomismavault.catalog;

import com.davidantasdev.nomismavault.catalog.internal.AssetRepository;
import com.davidantasdev.nomismavault.catalog.internal.AssetSplit;
import com.davidantasdev.nomismavault.catalog.internal.AssetSplitRepository;
import com.davidantasdev.nomismavault.catalog.internal.PriceHistoryRepository;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AssetCatalog {

  private final AssetRepository assetRepository;
  private final AssetSplitRepository splitRepository;
  private final PriceHistoryRepository priceHistoryRepository;
  private final Clock clock;

  public Asset get(Long assetId) {
    return assetRepository
        .findById(assetId)
        .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado"));
  }

  /**
   * Keeps splits from being registered until the trade commits. Take this lock before the portfolio
   * lock; the split registration uses the same order.
   */
  @Transactional(propagation = Propagation.MANDATORY)
  public Asset getForTrade(Long assetId) {
    return assetRepository
        .findForShare(assetId)
        .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado"));
  }

  /** Oldest first. */
  public List<Split> splitsOf(Long assetId) {
    return splitsOf(List.of(assetId)).getOrDefault(assetId, List.of());
  }

  public Map<Long, List<Split>> splitsOf(Collection<Long> assetIds) {
    return splitRepository.findAllByAssetIdInOrderByEffectiveDate(assetIds).stream()
        .collect(
            Collectors.groupingBy(
                split -> split.getAsset().getId(),
                Collectors.mapping(AssetSplit::toSplit, Collectors.toList())));
  }

  public List<ObservedPrice> observedPrices(Collection<Long> assetIds, LocalDate until) {
    return priceHistoryRepository.findObservedPrices(assetIds, until);
  }

  public List<Asset> findAll(Collection<Long> assetIds) {
    return assetRepository.findAllById(assetIds);
  }

  public void markQuoteAttempt(Long assetId) {
    assetRepository.markQuoteAttempt(assetId, LocalDateTime.now(clock));
  }
}
