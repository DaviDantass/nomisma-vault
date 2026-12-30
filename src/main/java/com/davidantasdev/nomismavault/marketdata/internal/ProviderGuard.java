package com.davidantasdev.nomismavault.marketdata.internal;

import com.davidantasdev.nomismavault.shared.MarketDataUnavailableException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/** Answers about one request (4xx) are never retried nor counted against the provider. */
@Component
public class ProviderGuard {

  private final CircuitBreakerRegistry circuitBreakers;
  private final Retry retry;

  public ProviderGuard(
      @Value("${market-data.circuit.open-duration}") Duration openDuration,
      @Value("${market-data.retry.wait}") Duration retryWait,
      MeterRegistry meterRegistry) {
    this.circuitBreakers =
        CircuitBreakerRegistry.of(
            CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .failureRateThreshold(50)
                .waitDurationInOpenState(openDuration)
                .permittedNumberOfCallsInHalfOpenState(2)
                .recordException(ProviderGuard::isProviderFailure)
                .ignoreException(exception -> !isProviderFailure(exception))
                .build());
    this.retry =
        Retry.of(
            "market-data",
            RetryConfig.custom()
                .maxAttempts(2)
                .waitDuration(retryWait)
                .retryOnException(ProviderGuard::isTransient)
                .build());
    TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(circuitBreakers).bindTo(meterRegistry);
  }

  public <T> T call(String provider, Supplier<T> request) {
    try {
      return retry.executeSupplier(
          () -> circuitBreakers.circuitBreaker(provider).executeSupplier(request));
    } catch (CallNotPermittedException exception) {
      throw new MarketDataUnavailableException("Provedor temporariamente indisponível", exception);
    }
  }

  private static boolean isProviderFailure(Throwable exception) {
    return exception instanceof MarketDataUnavailableException
        && !(exception.getCause() instanceof HttpClientErrorException);
  }

  private static boolean isTransient(Throwable exception) {
    return exception instanceof MarketDataUnavailableException
        && (exception.getCause() instanceof ResourceAccessException
            || exception.getCause() instanceof HttpServerErrorException);
  }
}
