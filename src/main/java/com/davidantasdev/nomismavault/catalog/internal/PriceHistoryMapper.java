package com.davidantasdev.nomismavault.catalog.internal;

import com.davidantasdev.nomismavault.shared.PlainDecimalMapper;
import org.mapstruct.*;

@Mapper(componentModel = "spring", uses = PlainDecimalMapper.class)
public interface PriceHistoryMapper {

  @Mapping(target = "assetId", source = "asset.id")
  @Mapping(target = "assetTicker", source = "asset.ticker")
  @Mapping(target = "assetName", source = "asset.name")
  PriceHistoryResponse toResponse(PriceHistory priceHistory);
}
