package com.davidantasdev.nomismavault.identity.internal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.davidantasdev.nomismavault.shared.TooManyAttemptsException;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class LoginLimiterTest {

  private final LoginLimiter limiter = new LoginLimiter(5, 3, Duration.ofMinutes(15));

  @Test
  void oneAddressCannotTryManyAccounts() {
    for (int i = 0; i < 3; i++) {
      limiter.register("user" + i, "1.1.1.1");
    }

    assertThrows(TooManyAttemptsException.class, () -> limiter.register("user4", "1.1.1.1"));
    assertDoesNotThrow(() -> limiter.register("user4", "2.2.2.2"));
  }

  @Test
  void successfulLoginsAreNotCounted() {
    for (int i = 0; i < 20; i++) {
      limiter.register("user", "1.1.1.1");
      limiter.succeeded("user", "1.1.1.1");
    }

    assertDoesNotThrow(() -> limiter.register("user", "1.1.1.1"));
  }
}
