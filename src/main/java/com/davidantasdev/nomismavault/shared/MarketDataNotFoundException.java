package com.davidantasdev.nomismavault.shared;

public class MarketDataNotFoundException extends RuntimeException {
  public MarketDataNotFoundException(String message) {
    super(message);
  }

  public MarketDataNotFoundException(String message, Throwable cause) {
    super(message, cause);
  }
}
