package com.davidantasdev.nomismavault.catalog.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.AssetUsage;
import com.davidantasdev.nomismavault.catalog.InvestmentCategory;
import com.davidantasdev.nomismavault.catalog.PriceRecorder;
import com.davidantasdev.nomismavault.shared.ConflictException;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AssetService {
  private final AssetRepository assetRepository;
  private final InvestmentCategoryRepository investmentCategoryRepository;
  private final List<AssetUsage> assetUsages;
  private final AssetMapper assetMapper;
  private final PriceRecorder priceRecorder;
  private final Clock clock;

  @Transactional(readOnly = true)
  public List<AssetResponse> findAll() {
    return assetMapper.toResponseList(assetRepository.findAll());
  }

  @Transactional(readOnly = true)
  public AssetResponse findById(Long id) {
    Asset asset =
        assetRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado"));
    return assetMapper.toResponse(asset);
  }

  @Transactional(readOnly = true)
  public AssetResponse findByTicker(String ticker) {
    Asset asset =
        assetRepository
            .findByTicker(ticker)
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        "Ativo com ticker " + ticker + " não encontrado"));
    return assetMapper.toResponse(asset);
  }

  @Transactional
  public AssetResponse create(Long categoryId, AssetRequest request) {
    Asset asset = assetMapper.toEntity(request);

    if (assetRepository.existsByTicker(asset.getTicker())) {
      throw new ConflictException("Já existe um ativo com o ticker " + asset.getTicker());
    }

    InvestmentCategory category =
        investmentCategoryRepository
            .findById(categoryId)
            .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada"));

    asset.setCategory(category);
    asset.setLastUpdate(LocalDateTime.now(clock));
    Asset saved = assetRepository.save(asset);
    return assetMapper.toResponse(saved);
  }

  @Transactional
  public AssetResponse update(Long id, Long categoryId, AssetRequest request) {
    Asset asset =
        assetRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado"));

    Asset assetData = assetMapper.toEntity(request);

    if (!asset.getTicker().equals(assetData.getTicker())
        && assetRepository.existsByTicker(assetData.getTicker())) {
      throw new ConflictException("Já existe um ativo com o ticker " + assetData.getTicker());
    }

    InvestmentCategory category =
        investmentCategoryRepository
            .findById(categoryId)
            .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada"));

    asset.setTicker(assetData.getTicker());
    asset.setName(assetData.getName());
    asset.setCategory(category);
    if (request.active() != null) {
      asset.setActive(request.active());
    }
    BigDecimal price = request.currentPrice();
    if (price == null) {
      asset.updateLastKnownPrice(null, null);
    } else if (asset.getCurrentPrice() == null || price.compareTo(asset.getCurrentPrice()) != 0) {
      priceRecorder.record(id, price);
    }

    return assetMapper.toResponse(asset);
  }

  /** Exclui um ativo nunca usado; com histórico, apenas o desativa. */
  @Transactional
  public void delete(Long id) {
    Asset asset =
        assetRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado"));

    if (isInUse(asset)) {
      asset.setActive(false);
    } else {
      assetRepository.delete(asset);
    }
  }

  private boolean isInUse(Asset asset) {
    return assetUsages.stream().anyMatch(usage -> usage.usesAsset(asset.getId()));
  }
}
