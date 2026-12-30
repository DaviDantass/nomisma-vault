package com.davidantasdev.nomismavault.identity.internal;

public record DataJWT(String token, String refreshToken) {

  /** Keeps the tokens out of logs. */
  @Override
  public String toString() {
    return "DataJWT[***]";
  }
}
