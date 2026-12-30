package com.davidantasdev.nomismavault.marketdata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.davidantasdev.nomismavault.marketdata.internal.ProviderGuard;
import com.davidantasdev.nomismavault.shared.MarketDataNotFoundException;
import com.davidantasdev.nomismavault.shared.MarketDataRateLimitException;
import com.davidantasdev.nomismavault.shared.MarketDataUnavailableException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

class ProviderGuardTest {

  private static final Duration OPEN = Duration.ofMillis(200);

  private final ProviderGuard guard =
      new ProviderGuard(OPEN, Duration.ofMillis(1), new SimpleMeterRegistry());
  private final AtomicInteger calls = new AtomicInteger();
  private RuntimeException failure;

  @BeforeEach
  void providerTimesOut() {
    failure = new MarketDataUnavailableException("timeout", new ResourceAccessException("timeout"));
  }

  @Test
  void aTransientFailureIsRetriedOnce() {
    assertEquals(
        "ok",
        guard.call(
            "p",
            () -> {
              if (calls.incrementAndGet() == 1) {
                throw failure;
              }
              return "ok";
            }));
    assertEquals(2, calls.get());
  }

  @Test
  void theCircuitOpensAndRecovers() throws Exception {
    openCircuit();
    int before = calls.get();

    assertThrows(MarketDataUnavailableException.class, this::request);
    assertEquals(before, calls.get(), "an open circuit must not reach the provider");
    assertEquals("ok", guard.call("other", () -> "ok"));

    Thread.sleep(OPEN.plusMillis(50));
    failure = null;
    assertEquals("ok", request());
    assertEquals("ok", request());
    assertEquals("ok", request());
  }

  @Test
  void rejectedRequestsAreNeitherRetriedNorCountedAsFailures() {
    for (RuntimeException answer :
        new RuntimeException[] {
          new MarketDataNotFoundException("404"),
          new MarketDataRateLimitException("429", null),
          new MarketDataUnavailableException(
              "403", new HttpClientErrorException(HttpStatus.FORBIDDEN))
        }) {
      failure = answer;
      calls.set(0);
      for (int i = 0; i < 10; i++) {
        assertThrows(answer.getClass(), this::request);
      }
      assertEquals(10, calls.get());
    }
  }

  private void openCircuit() {
    for (int i = 0; i < 3; i++) {
      assertThrows(MarketDataUnavailableException.class, this::request);
    }
  }

  private String request() {
    return guard.call(
        "p",
        () -> {
          calls.incrementAndGet();
          if (failure != null) {
            throw failure;
          }
          return "ok";
        });
  }
}
