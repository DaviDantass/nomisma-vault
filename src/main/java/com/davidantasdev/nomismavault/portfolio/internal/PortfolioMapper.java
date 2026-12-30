package com.davidantasdev.nomismavault.portfolio.internal;

import org.mapstruct.*;

@Mapper(
    componentModel = "spring",
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface PortfolioMapper {

  PortfolioResponse toResponse(Portfolio portfolio);

  @Mapping(target = "userId", ignore = true)
  @Mapping(target = "id", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  Portfolio toEntity(PortfolioRequest portfolioRequest);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "userId", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  void updateEntityFromRequest(PortfolioRequest request, @MappingTarget Portfolio portfolio);
}
