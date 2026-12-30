package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.shared.PlainDecimalMapper;
import org.mapstruct.*;

@Mapper(componentModel = "spring", uses = PlainDecimalMapper.class)
public interface TransactionMapper {

  @Mapping(target = "portfolioId", source = "portfolio.id")
  @Mapping(target = "assetId", source = "asset.id")
  TransactionResponse toResponse(Transaction transaction);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "portfolio", ignore = true)
  @Mapping(target = "asset", ignore = true)
  @Mapping(target = "totalAmount", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  Transaction toEntity(TransactionRequest request);
}
