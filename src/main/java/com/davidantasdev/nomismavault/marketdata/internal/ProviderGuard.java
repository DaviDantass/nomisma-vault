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
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/**
 * Protege as chamadas a provedores externos.
 *
 * <p>Uma falha passageira é tentada mais uma vez. Se as falhas continuam, o circuito abre e as
 * chamadas seguintes falham na hora, sem esperar o timeout. Ticker inexistente e limite excedido
 * são respostas válidas do provedor: não são repetidos nem contam como falha.
 */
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
                .recordExceptions(MarketDataUnavailableException.class)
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

  private static boolean isTransient(Throwable exception) {
    return exception instanceof MarketDataUnavailableException
        && (exception.getCause() instanceof ResourceAccessException
            || exception.getCause() instanceof HttpServerErrorException);
  }
}
