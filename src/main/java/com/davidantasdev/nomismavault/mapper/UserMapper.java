package com.davidantasdev.nomismavault.mapper;

import com.davidantasdev.nomismavault.dto.request.UserRequest;
import com.davidantasdev.nomismavault.dto.response.UserResponse;
import com.davidantasdev.nomismavault.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

  UserResponse toResponse(User user);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "role", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  @Mapping(target = "portfolios", ignore = true)
  @Mapping(target = "priceAlerts", ignore = true)
  @Mapping(target = "updatedAt", ignore = true)
  @Mapping(target = "authorities", ignore = true)
  User toEntity(UserRequest request);
}
