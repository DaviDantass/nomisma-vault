package com.davidantasdev.nomismavault.shared;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import com.davidantasdev.nomismavault.marketdata.AssetQuoteDTO;
import com.davidantasdev.nomismavault.marketdata.internal.EconomicIndicatorProvider.EconomicObservation;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.registry.HealthContributorRegistry;

class ObservabilityTest extends ApiTestSupport {

  @Autowired private HealthContributorRegistry healthContributors;

  @Test
  void onlyHealthIsPublicAndItChecksTheDatabaseWithoutLeakingDetails() throws Exception {
    mockMvc
        .perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.components").doesNotExist());
    assertNotNull(healthContributors.getContributor("db"));

    mockMvc.perform(get("/actuator/prometheus")).andExpect(status().isUnauthorized());
    mockMvc
        .perform(get("/actuator/prometheus").header("Authorization", "Bearer " + newUser().token()))
        .andExpect(status().isForbidden());
  }

  @Test
  void everyResponseCarriesASafeRequestId() throws Exception {
    mockMvc
        .perform(get("/actuator/health").header("X-Request-Id", "abc-123"))
        .andExpect(header().string("X-Request-Id", "abc-123"));

    String replaced =
        mockMvc
            .perform(get("/api/v1/me").header("X-Request-Id", "x INFO forged"))
            .andExpect(status().isUnauthorized())
            .andReturn()
            .getResponse()
            .getHeader("X-Request-Id");
    assertNotNull(replaced);
    assertNotEquals("x INFO forged", replaced);
  }

  @Test
  void quotesAndIndicatorsShareOneCacheEntryRegardlessOfCase() throws Exception {
    String ticker = unique("C");
    String token = newUser().token();
    when(marketDataProvider.getQuote(ticker))
        .thenReturn(
            new AssetQuoteDTO(
                ticker, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, LocalDateTime.now()));
    when(economicIndicatorProvider.getLatest(anyString()))
        .thenReturn(new EconomicObservation(BigDecimal.ONE, LocalDate.of(2026, 1, 5)));

    for (String path :
        new String[] {
          "/market/quote/" + ticker,
          "/market/quote/" + ticker.toLowerCase(Locale.ROOT),
          "/market/indicators/ipca",
          "/market/indicators/IPCA"
        }) {
      call(GET, path, token, null).andExpect(status().isOk());
    }

    verify(marketDataProvider, times(1)).getQuote(ticker);
    verify(economicIndicatorProvider, times(1)).getLatest("433");
  }
}
