package com.davidantasdev.nomismavault.shared;

public class MarketDataRateLimitException extends RuntimeException {
  public MarketDataRateLimitException(String message, Throwable cause) {
    super(message, cause);
  }
}
