package com.davidantasdev.nomismavault.alerts.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.AssetCatalog;
import com.davidantasdev.nomismavault.shared.BusinessException;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PriceAlertService {
  private final PriceAlertRepository priceAlertRepository;
  private final AssetCatalog assetCatalog;
  private final PriceAlertMapper priceAlertMapper;

  public Page<PriceAlertResponse> findAllByUser(Long userId, Pageable pageable) {
    return priceAlertRepository.findAllByUserId(userId, pageable).map(priceAlertMapper::toResponse);
  }

  public Page<PriceAlertResponse> findActiveByUser(Long userId, Pageable pageable) {
    return priceAlertRepository
        .findAllByUserIdAndIsActiveTrue(userId, pageable)
        .map(priceAlertMapper::toResponse);
  }

  public PriceAlertResponse findById(Long userId, Long alertId) {
    return priceAlertMapper.toResponse(findOwned(userId, alertId));
  }

  @Transactional
  public PriceAlertResponse create(Long userId, PriceAlertRequest request) {
    Asset asset = assetCatalog.get(request.assetId());
    if (!asset.isActive()) {
      throw new BusinessException("Ativo desativado não aceita novos alertas");
    }
    PriceAlert alert = priceAlertMapper.toEntity(request);
    alert.setUserId(userId);
    alert.setAsset(asset);
    alert.setIsActive(true);
    return priceAlertMapper.toResponse(priceAlertRepository.save(alert));
  }

  @Transactional
  public PriceAlertResponse deactivate(Long userId, Long alertId) {
    PriceAlert alert = findOwned(userId, alertId);
    alert.setIsActive(false);
    return priceAlertMapper.toResponse(alert);
  }

  @Transactional
  public void delete(Long userId, Long alertId) {
    priceAlertRepository.delete(findOwned(userId, alertId));
  }

  @Transactional
  public PriceAlertResponse updatePrice(Long userId, Long alertId, BigDecimal newPrice) {
    if (newPrice == null || newPrice.signum() <= 0) {
      throw new BusinessException("Preço alvo deve ser maior que 0");
    }
    PriceAlert alert = findOwned(userId, alertId);
    alert.setTargetPrice(newPrice);
    return priceAlertMapper.toResponse(priceAlertRepository.save(alert));
  }

  private PriceAlert findOwned(Long userId, Long alertId) {
    return priceAlertRepository
        .findByIdAndUserId(alertId, userId)
        .orElseThrow(() -> new ResourceNotFoundException("Alerta não encontrado"));
  }
}
