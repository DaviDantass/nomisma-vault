package com.davidantasdev.nomismavault.mapper;

import com.davidantasdev.nomismavault.dto.response.PriceHistoryResponse;
import com.davidantasdev.nomismavault.entity.PriceHistory;
import java.util.List;
import org.mapstruct.*;

@Mapper(componentModel = "spring", uses = PlainDecimalMapper.class)
public interface PriceHistoryMapper {

  @Mapping(target = "assetId", source = "asset.id")
  @Mapping(target = "assetTicker", source = "asset.ticker")
  @Mapping(target = "assetName", source = "asset.name")
  PriceHistoryResponse toResponse(PriceHistory priceHistory);

  List<PriceHistoryResponse> toResponseList(List<PriceHistory> priceHistories);
}
