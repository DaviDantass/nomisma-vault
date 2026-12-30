package com.davidantasdev.nomismavault.mapper;

import com.davidantasdev.nomismavault.dto.response.InvestmentResponse;
import com.davidantasdev.nomismavault.entity.Investment;
import org.mapstruct.*;

@Mapper(componentModel = "spring", uses = PlainDecimalMapper.class)
public interface InvestmentMapper {

  @Mapping(target = "portfolioId", source = "portfolio.id")
  @Mapping(target = "assetId", source = "asset.id")
  InvestmentResponse toResponse(Investment investment);
}
