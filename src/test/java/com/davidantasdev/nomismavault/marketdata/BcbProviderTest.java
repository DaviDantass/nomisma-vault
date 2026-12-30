package com.davidantasdev.nomismavault.marketdata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.davidantasdev.nomismavault.marketdata.internal.BcbEconomicIndicatorProvider;
import com.davidantasdev.nomismavault.marketdata.internal.EconomicIndicatorProvider.EconomicObservation;
import com.davidantasdev.nomismavault.marketdata.internal.ProviderGuard;
import com.davidantasdev.nomismavault.shared.MarketDataNotFoundException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class BcbProviderTest {

  private static final LocalDate FROM = LocalDate.of(2026, 1, 5);
  private static final LocalDate TO = LocalDate.of(2026, 1, 6);
  private static final String RANGE =
      "https://bcb.test/sgs.12/dados?formato=json&dataInicial=05/01/2026&dataFinal=06/01/2026";

  private final RestTemplate restTemplate = new RestTemplate();
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
  private final BcbEconomicIndicatorProvider provider =
      new BcbEconomicIndicatorProvider(
          restTemplate,
          "https://bcb.test/sgs",
          new ProviderGuard(
              Duration.ofSeconds(30), Duration.ofMillis(1), new SimpleMeterRegistry()));

  @Test
  void readsAPeriod() {
    server
        .expect(requestTo(RANGE))
        .andRespond(
            withSuccess(
                "[{\"data\":\"05/01/2026\",\"valor\":\"0.050788\"}]", MediaType.APPLICATION_JSON));

    assertEquals(
        List.of(new EconomicObservation(new BigDecimal("0.050788"), FROM)),
        provider.getBetween("12", FROM, TO));
  }

  @Test
  void aPeriodWithoutValuesIsEmptyButAMissingLatestValueIsAnError() {
    server.expect(requestTo(RANGE)).andRespond(withResourceNotFound());
    server
        .expect(requestTo("https://bcb.test/sgs.12/dados/ultimos/1?formato=json"))
        .andRespond(withResourceNotFound());

    assertTrue(provider.getBetween("12", FROM, TO).isEmpty());
    assertThrows(MarketDataNotFoundException.class, () -> provider.getLatest("12"));
  }
}
