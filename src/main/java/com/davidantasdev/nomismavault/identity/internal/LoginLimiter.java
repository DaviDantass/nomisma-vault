package com.davidantasdev.nomismavault.identity.internal;

import com.davidantasdev.nomismavault.shared.TooManyAttemptsException;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Counts failures per account and address together, so nobody can lock out someone else. */
@Component
public class LoginLimiter {

  private final Cache<String, AtomicInteger> attempts;
  private final int maxPerAccount;
  private final int maxPerAddress;
  private final Duration window;

  public LoginLimiter(
      @Value("${login.max-failures-per-account}") int maxPerAccount,
      @Value("${login.max-failures-per-address}") int maxPerAddress,
      @Value("${login.window}") Duration window) {
    this.maxPerAccount = maxPerAccount;
    this.maxPerAddress = maxPerAddress;
    this.window = window;
    this.attempts = Caffeine.newBuilder().maximumSize(100_000).expireAfterWrite(window).build();
  }

  /** Counts before checking the password so that parallel attempts cannot exceed the limit. */
  void register(String email, String address) {
    count(accountKey(email, address), maxPerAccount);
    count(address, maxPerAddress);
  }

  void succeeded(String email, String address) {
    attempts.invalidate(accountKey(email, address));
    AtomicInteger byAddress = attempts.getIfPresent(address);
    if (byAddress != null) {
      byAddress.decrementAndGet();
    }
  }

  private void count(String key, int max) {
    if (attempts.get(key, ignored -> new AtomicInteger()).incrementAndGet() > max) {
      throw new TooManyAttemptsException("Muitas tentativas de login; tente mais tarde", window);
    }
  }

  private static String accountKey(String email, String address) {
    return email.trim().toLowerCase(Locale.ROOT) + "|" + address;
  }
}
