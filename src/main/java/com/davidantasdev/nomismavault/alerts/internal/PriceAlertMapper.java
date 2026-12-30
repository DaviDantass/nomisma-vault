package com.davidantasdev.nomismavault.alerts.internal;

import com.davidantasdev.nomismavault.shared.PlainDecimalMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = PlainDecimalMapper.class)
public interface PriceAlertMapper {
  @Mapping(target = "assetId", source = "asset.id")
  PriceAlertResponse toResponse(PriceAlert priceAlert);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "userId", ignore = true)
  @Mapping(target = "asset", ignore = true)
  @Mapping(target = "isActive", ignore = true)
  @Mapping(target = "triggeredAt", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  PriceAlert toEntity(PriceAlertRequest request);
}
