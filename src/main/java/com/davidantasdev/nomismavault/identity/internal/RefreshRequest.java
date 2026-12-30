package com.davidantasdev.nomismavault.identity.internal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefreshRequest(
    @NotBlank(message = "Refresh token é obrigatório")
        @Size(max = 200, message = "Refresh token inválido")
        String refreshToken) {

  @Override
  public String toString() {
    return "RefreshRequest[***]";
  }
}
