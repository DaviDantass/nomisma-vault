package com.davidantasdev.nomismavault.catalog.internal;

import com.davidantasdev.nomismavault.catalog.InvestmentCategory;
import java.util.List;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface InvestmentCategoryMapper {

  InvestmentCategoryResponse toResponse(InvestmentCategory category);

  @Mapping(target = "id", ignore = true)
  InvestmentCategory toEntity(InvestmentCategoryRequest request);

  @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
  @Mapping(target = "id", ignore = true)
  void updateEntityFromRequest(
      InvestmentCategoryRequest request, @MappingTarget InvestmentCategory category);

  List<InvestmentCategoryResponse> toResponseList(List<InvestmentCategory> categories);
}
