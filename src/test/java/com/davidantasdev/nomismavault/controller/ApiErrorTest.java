package com.davidantasdev.nomismavault.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import com.davidantasdev.nomismavault.exception.MarketDataRateLimitException;
import com.davidantasdev.nomismavault.exception.MarketDataUnavailableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class ApiErrorTest extends ApiTestSupport {

  @Test
  void malformedJsonAndWrongTypesReturn400() throws Exception {
    TestUser user = newUser();
    expect(call(POST, "/auth/login", null, "{"), 400);
    expect(call(GET, "/assets/abc", user.token(), null), 400);
    expect(
        call(
            POST,
            "/me/alerts",
            user.token(),
            "{\"assetId\":1,\"targetPrice\":1,\"condition\":\"SIDEWAYS\"}"),
        400);
  }

  @ParameterizedTest
  @ValueSource(strings = {"doesNotExist", "user.password"})
  void sortingIsLimitedToPublicFields(String property) throws Exception {
    TestUser user = newUser();
    expect(call(GET, "/me/portfolios?sort=" + property, user.token(), null), 400);
    call(GET, "/me/portfolios?sort=name,desc", user.token(), null).andExpect(status().isOk());
  }

  @Test
  void unknownRouteAndMethodReturn404And405() throws Exception {
    TestUser user = newUser();
    expect(call(GET, "/users/" + user.id() + "/portfolios", user.token(), null), 404);
    expect(call(DELETE, "/me/dashboard", user.token(), null), 405);
  }

  @Test
  void duplicatesReturn409() throws Exception {
    TestUser user = newUser();
    String portfolio = "{\"name\":\"Same name\"}";
    call(POST, "/me/portfolios", user.token(), portfolio).andExpect(status().isCreated());
    expect(call(POST, "/me/portfolios", user.token(), portfolio), 409);
    expect(
        call(
            POST,
            "/auth/register",
            null,
            "{\"name\":\"x\",\"email\":\"%s\",\"password\":\"%s\"}"
                .formatted(user.email(), PASSWORD)),
        409);
  }

  @Test
  void validationListsTheInvalidFields() throws Exception {
    TestUser user = newUser();
    expect(
            call(POST, "/me/portfolios", user.token(), "{\"name\":\"" + "x".repeat(101) + "\"}"),
            400)
        .andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
  }

  @Test
  void securityErrorsUseTheSameFormat() throws Exception {
    expect(call(GET, "/me", null, null), 401);
    expect(call(DELETE, "/assets/1", newUser().token(), null), 403);
  }

  @Test
  void providerFailuresReturn503AndUnexpectedErrorsHideInternals() throws Exception {
    TestUser user = newUser();
    when(marketDataProvider.getQuote("DOWN"))
        .thenThrow(new MarketDataUnavailableException("Provedor indisponível", null));
    when(marketDataProvider.getQuote("LIMIT"))
        .thenThrow(new MarketDataRateLimitException("Limite atingido", null));
    expect(call(GET, "/market/quote/DOWN", user.token(), null), 503);
    expect(call(GET, "/market/quote/LIMIT", user.token(), null), 503);

    when(economicIndicatorProvider.getLatest(any()))
        .thenThrow(new IllegalStateException("secret internal detail"));
    expect(call(GET, "/market/indicators/selic", user.token(), null), 500)
        .andExpect(jsonPath("$.detail").value("Erro interno do servidor"));
  }

  private static ResultActions expect(ResultActions result, int status) throws Exception {
    return result
        .andExpect(status().is(status))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(status))
        .andExpect(jsonPath("$.detail").isNotEmpty())
        .andExpect(jsonPath("$.instance").isNotEmpty());
  }
}
