package com.davidantasdev.nomismavault.mapper;

import com.davidantasdev.nomismavault.dto.request.AssetRequest;
import com.davidantasdev.nomismavault.dto.response.AssetResponse;
import com.davidantasdev.nomismavault.entity.Asset;
import java.util.List;
import org.mapstruct.*;

@Mapper(componentModel = "spring", uses = PlainDecimalMapper.class)
public interface AssetMapper {

  @Mapping(target = "categoryName", source = "category.name")
  @Mapping(target = "riskLevel", source = "category.riskLevel")
  AssetResponse toResponse(Asset asset);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "category", ignore = true)
  @Mapping(target = "lastUpdate", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  @Mapping(target = "active", ignore = true)
  @Mapping(target = "lastQuoteAttemptAt", ignore = true)
  Asset toEntity(AssetRequest request);

  List<AssetResponse> toResponseList(List<Asset> assets);
}
