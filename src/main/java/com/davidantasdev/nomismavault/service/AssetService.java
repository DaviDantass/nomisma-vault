package com.davidantasdev.nomismavault.service;

import com.davidantasdev.nomismavault.dto.request.AssetRequest;
import com.davidantasdev.nomismavault.dto.response.AssetResponse;
import com.davidantasdev.nomismavault.entity.Asset;
import com.davidantasdev.nomismavault.entity.InvestmentCategory;
import com.davidantasdev.nomismavault.exception.ConflictException;
import com.davidantasdev.nomismavault.exception.ResourceNotFoundException;
import com.davidantasdev.nomismavault.mapper.AssetMapper;
import com.davidantasdev.nomismavault.repository.AssetRepository;
import com.davidantasdev.nomismavault.repository.InvestmentCategoryRepository;
import com.davidantasdev.nomismavault.repository.InvestmentRepository;
import com.davidantasdev.nomismavault.repository.PriceAlertRepository;
import com.davidantasdev.nomismavault.repository.TransactionRepository;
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
  private final TransactionRepository transactionRepository;
  private final InvestmentRepository investmentRepository;
  private final PriceAlertRepository priceAlertRepository;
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
    return transactionRepository.existsByAsset(asset)
        || investmentRepository.existsByAsset(asset)
        || priceAlertRepository.existsByAsset(asset);
  }
}
