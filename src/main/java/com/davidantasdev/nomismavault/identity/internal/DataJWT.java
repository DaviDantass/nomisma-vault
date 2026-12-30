package com.davidantasdev.nomismavault.identity.internal;

/**
 * @param token token de acesso, curto e enviado em cada requisição
 * @param refreshToken vale uma vez, para obter um novo par em {@code /auth/refresh}
 */
public record DataJWT(String token, String refreshToken) {

  /** Evita que os tokens apareçam em logs. */
  @Override
  public String toString() {
    return "DataJWT[***]";
  }
}
