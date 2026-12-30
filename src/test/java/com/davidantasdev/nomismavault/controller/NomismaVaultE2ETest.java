package com.davidantasdev.nomismavault.controller;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import com.davidantasdev.nomismavault.dto.response.AssetQuoteDTO;
import com.davidantasdev.nomismavault.exception.MarketDataUnavailableException;
import com.davidantasdev.nomismavault.marketdata.economic.EconomicIndicatorProvider.EconomicObservation;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class NomismaVaultE2ETest extends ApiTestSupport {

  @Test
  void profilePortfolioAndDashboardWorkWithoutUserIdInUrl() throws Exception {
    TestUser user = newUser();
    long portfolioId = newPortfolio(user);

    call(GET, "/me", user.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(user.id()))
        .andExpect(jsonPath("$.email").value(user.email()));
    call(GET, "/me/portfolios", user.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(portfolioId));
    call(GET, "/me/dashboard", user.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.portfoliosCount").value(1))
        .andExpect(jsonPath("$.portfolios[0].portfolioId").value(portfolioId));
  }

  @Test
  void userManagesOwnAlertsWithStablePagination() throws Exception {
    TestUser owner = newUser();
    TestUser intruder = newUser();
    String body =
        "{\"assetId\":%d,\"targetPrice\":12.50,\"condition\":\"ABOVE\"}".formatted(newAsset("10"));
    long alertId =
        idOf(
            call(POST, "/me/alerts", owner.token(), body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(owner.id())));

    call(GET, "/me/alerts?page=0&size=5", owner.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(alertId))
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(5))
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.totalPages").value(1))
        .andExpect(jsonPath("$.first").value(true))
        .andExpect(jsonPath("$.last").value(true));
    call(GET, "/me/alerts/" + alertId, intruder.token(), null).andExpect(status().isNotFound());
    call(PATCH, "/me/alerts/" + alertId + "/deactivate", owner.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.isActive").value(false));
  }

  @Test
  void userReadsSupportedEconomicIndicator() throws Exception {
    when(economicIndicatorProvider.getLatest("11"))
        .thenReturn(new EconomicObservation(new BigDecimal("14.15"), LocalDate.of(2026, 9, 18)));

    call(GET, "/market/indicators/selic", newUser().token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.indicator").value("selic"))
        .andExpect(jsonPath("$.seriesCode").value("11"))
        .andExpect(jsonPath("$.name").value("SELIC diária"))
        .andExpect(jsonPath("$.value").value(14.15))
        .andExpect(jsonPath("$.referenceDate").value("2026-09-18"));
  }

  @Test
  void adminManagesCategoryAndAssetEndToEnd() throws Exception {
    String token = newAdmin().token();
    String category =
        "{\"name\":\"%s\",\"description\":\"Integration\",\"riskLevel\":\"LOW\"}"
            .formatted(unique("Category "));
    long categoryId =
        idOf(call(POST, "/categories", token, category).andExpect(status().isCreated()));
    String asset = "{\"ticker\":\"%s\",\"name\":\"%s\",\"categoryId\":%d,\"currentPrice\":%s}";
    String ticker = unique("E2E");
    long assetId =
        idOf(
            call(POST, "/assets", token, asset.formatted(ticker, "Asset", categoryId, "10.50"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticker").value(ticker)));

    call(PUT, "/assets/" + assetId, token, asset.formatted(ticker, "Updated", categoryId, "12.75"))
        .andExpect(status().isOk());
    call(GET, "/assets/" + assetId, token, null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Updated"))
        .andExpect(jsonPath("$.currentPrice").value(12.75));
    call(DELETE, "/assets/" + assetId, token, null).andExpect(status().isNoContent());
    call(GET, "/assets/" + assetId, token, null).andExpect(status().isNotFound());
  }

  @Test
  void anotherUsersPortfolioLooksNonexistent() throws Exception {
    TestUser intruder = newUser();
    String portfolio = "/me/portfolios/" + newPortfolio(newUser());

    for (String path : List.of("", "/summary", "/investments", "/transactions")) {
      call(GET, portfolio + path, intruder.token(), null)
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.status").value(404));
    }
    call(DELETE, portfolio, intruder.token(), null).andExpect(status().isNotFound());
  }

  @Test
  void marketQuoteUsesInternalProviderAndCachesRepeatedRequests() throws Exception {
    TestUser user = newUser();
    when(marketDataProvider.getQuote("PETR4"))
        .thenReturn(
            new AssetQuoteDTO(
                "PETR4",
                new BigDecimal("38.50"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                LocalDateTime.now()));

    for (int request = 0; request < 2; request++) {
      call(GET, "/market/quote/petr4", user.token(), null)
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.ticker").value("PETR4"))
          .andExpect(jsonPath("$.price").value(38.50));
    }
    verify(marketDataProvider, times(1)).getQuote("PETR4");
  }

  @Test
  void userBuysAndPartiallySellsButCannotSellMoreThanOwned() throws Exception {
    TestUser owner = newUser();
    long assetId = newAsset("20.00");
    long portfolioId = newPortfolio(owner);
    String portfolio = "/me/portfolios/" + portfolioId;
    String date = "2026-09-21";

    long buyId =
        idOf(
            trade(owner, portfolioId, assetId, "BUY", "10", "20.00", date, "0")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(200.00)));

    String positions =
        call(GET, portfolio + "/investments", owner.token(), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].quantity").value(10))
            .andExpect(jsonPath("$.content[0].averagePrice").value(20.00))
            .andReturn()
            .getResponse()
            .getContentAsString();
    int investmentId = JsonPath.read(positions, "$.content[0].id");
    String ticker =
        jdbcTemplate.queryForObject(
            "select ticker from assets where id = ?", String.class, assetId);
    when(marketDataProvider.getQuote(ticker))
        .thenThrow(new MarketDataUnavailableException("Market unavailable", null));
    call(GET, portfolio + "/investments/" + investmentId + "/pnl", owner.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.currentPrice").value(20.00))
        .andExpect(jsonPath("$.usingFallbackPrice").value(true));
    call(GET, portfolio + "/summary", owner.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.positionsCount").value(1));

    long sellId =
        idOf(
            trade(owner, portfolioId, assetId, "SELL", "4", "25.00", date, "0")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(100.00)));
    call(GET, portfolio + "/investments", owner.token(), null)
        .andExpect(jsonPath("$.content[0].quantity").value(6))
        .andExpect(jsonPath("$.content[0].averagePrice").value(20.00));
    trade(owner, portfolioId, assetId, "SELL", "7", "25.00", date, "0")
        .andExpect(status().isBadRequest());
    trade(newUser(), portfolioId, assetId, "BUY", "1", "20.00", date, "0")
        .andExpect(status().isNotFound());

    call(DELETE, portfolio + "/transactions/" + sellId, owner.token(), null)
        .andExpect(status().isNoContent());
    call(GET, portfolio + "/investments", owner.token(), null)
        .andExpect(jsonPath("$.content[0].quantity").value(10));
    call(DELETE, portfolio + "/transactions/" + buyId, owner.token(), null)
        .andExpect(status().isNoContent());
    call(GET, portfolio + "/investments", owner.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isEmpty());
  }
}
