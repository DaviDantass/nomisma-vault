package com.davidantasdev.nomismavault.alerts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.davidantasdev.nomismavault.alerts.internal.AlertCondition;
import com.davidantasdev.nomismavault.alerts.internal.PriceAlert;
import com.davidantasdev.nomismavault.alerts.internal.PriceAlertMapper;
import com.davidantasdev.nomismavault.alerts.internal.PriceAlertRepository;
import com.davidantasdev.nomismavault.alerts.internal.PriceAlertRequest;
import com.davidantasdev.nomismavault.alerts.internal.PriceAlertService;
import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.AssetCatalog;
import com.davidantasdev.nomismavault.shared.BusinessException;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PriceAlertServiceTest {

  @Mock PriceAlertRepository priceAlertRepository;
  @Mock AssetCatalog assetCatalog;
  @Mock PriceAlertMapper priceAlertMapper;
  @InjectMocks PriceAlertService priceAlertService;

  @Test
  void createAssociatesUserAndAssetAndActivatesAlert() {
    Asset asset = new Asset();
    PriceAlert alert = new PriceAlert();
    PriceAlertRequest request =
        new PriceAlertRequest(2L, new BigDecimal("30.00"), AlertCondition.ABOVE);

    when(assetCatalog.get(2L)).thenReturn(asset);
    when(priceAlertMapper.toEntity(request)).thenReturn(alert);
    when(priceAlertRepository.save(alert)).thenReturn(alert);

    priceAlertService.create(1L, request);

    assertEquals(1L, alert.getUserId());
    assertEquals(asset, alert.getAsset());
    assertEquals(Boolean.TRUE, alert.getIsActive());
    verify(priceAlertRepository).save(alert);
  }

  @Test
  void deactivateMarksOwnedAlertAsInactive() {
    PriceAlert alert = new PriceAlert();
    when(priceAlertRepository.findByIdAndUserId(3L, 1L)).thenReturn(Optional.of(alert));

    priceAlertService.deactivate(1L, 3L);

    assertFalse(alert.getIsActive());
  }

  @Test
  void updatePricePersistsPositiveValue() {
    PriceAlert alert = new PriceAlert();
    BigDecimal newPrice = new BigDecimal("42.50");
    when(priceAlertRepository.findByIdAndUserId(3L, 1L)).thenReturn(Optional.of(alert));
    when(priceAlertRepository.save(alert)).thenReturn(alert);

    priceAlertService.updatePrice(1L, 3L, newPrice);

    assertEquals(newPrice, alert.getTargetPrice());
    verify(priceAlertRepository).save(alert);
  }

  @Test
  void updatePriceRejectsZero() {
    assertThrows(
        BusinessException.class, () -> priceAlertService.updatePrice(1L, 3L, BigDecimal.ZERO));

    verify(priceAlertRepository, never()).save(any());
  }

  @Test
  void updatePriceRejectsNull() {
    assertThrows(BusinessException.class, () -> priceAlertService.updatePrice(1L, 3L, null));

    verify(priceAlertRepository, never()).save(any());
  }
}
