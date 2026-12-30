package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.shared.PlainDecimalMapper;
import org.mapstruct.*;

@Mapper(componentModel = "spring", uses = PlainDecimalMapper.class)
public interface InvestmentMapper {

  @Mapping(target = "portfolioId", source = "portfolio.id")
  @Mapping(target = "assetId", source = "asset.id")
  InvestmentResponse toResponse(Investment investment);
}
