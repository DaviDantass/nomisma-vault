package com.davidantasdev.nomismavault.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

class SessionTest extends ApiTestSupport {

  private record Tokens(String access, String refresh) {}

  @Test
  void refreshRotatesTheTokenAndReuseRevokesTheWholeSession() throws Exception {
    Tokens first = login(newUser());
    Tokens second = refresh(first);
    call(GET, "/me", second.access(), null).andExpect(status().isOk());

    refreshStatus(first.refresh(), 401);

    refreshStatus(second.refresh(), 401);
  }

  @Test
  void simultaneousUsesOfOneTokenNeverYieldTwoSessions() throws Exception {
    Tokens tokens = login(newUser());
    Callable<Integer> attempt =
        () ->
            call(POST, "/auth/refresh", null, body(tokens.refresh()))
                .andReturn()
                .getResponse()
                .getStatus();
    List<Integer> results = new ArrayList<>();
    try (var executor = Executors.newFixedThreadPool(4)) {
      for (var result : executor.invokeAll(Collections.nCopies(4, attempt))) {
        results.add(result.get());
      }
    }
    assertEquals(1, Collections.frequency(results, 200));
    assertEquals(3, Collections.frequency(results, 401));
  }

  @Test
  void logoutEndsOnlyThatSession() throws Exception {
    TestUser user = newUser();
    Tokens phone = login(user);
    Tokens laptop = login(user);

    call(POST, "/auth/logout", null, body(phone.refresh())).andExpect(status().isNoContent());

    refreshStatus(phone.refresh(), 401);
    refreshStatus(laptop.refresh(), 200);
  }

  @Test
  void changingThePasswordEndsEverySession() throws Exception {
    TestUser user = newUser();
    Tokens tokens = login(user);
    String change =
        "{\"name\":\"n\",\"email\":\"%s\",\"currentPassword\":\"%s\",\"newPassword\":\"Another123\"}"
            .formatted(user.email(), PASSWORD);

    call(PUT, "/me", tokens.access(), change).andExpect(status().isOk());

    call(GET, "/me", tokens.access(), null).andExpect(status().isUnauthorized());
    refreshStatus(tokens.refresh(), 401);
  }

  @Test
  void aConcurrentNameEditCannotUndoAPasswordChange() throws Exception {
    TestUser user = newUser();
    String rename = "{\"name\":\"Late\",\"email\":\"%s\"}".formatted(user.email());

    int response =
        whileUncommitted(
            () ->
                jdbcTemplate.update(
                    "update users set password = 'new-hash', session_version = 1 where id = ?",
                    user.id()),
            () -> call(PUT, "/me", user.token(), rename).andReturn().getResponse().getStatus());

    assertEquals(200, response);
    var row = jdbcTemplate.queryForMap("select * from users where id = ?", user.id());
    assertEquals("Late", row.get("name"));
    assertEquals("new-hash", row.get("password"));
    assertEquals(1, row.get("session_version"));
  }

  @Test
  void expiredAndMalformedTokensAreRejected() throws Exception {
    TestUser user = newUser();
    Tokens tokens = login(user);
    jdbcTemplate.update(
        "update user_sessions set expires_at = now() - interval '2 days' where user_id = ?",
        user.id());

    refreshStatus(tokens.refresh(), 401);
    refreshStatus("garbage", 401);
    refreshStatus("not-a-uuid.secret", 401);
  }

  @Test
  void onlyTheHashOfTheRefreshTokenIsStored() throws Exception {
    TestUser user = newUser();
    Tokens tokens = login(user);
    String secret = tokens.refresh().substring(tokens.refresh().indexOf('.') + 1);

    String row =
        jdbcTemplate
            .queryForMap("select * from user_sessions where user_id = ?", user.id())
            .toString();

    assertFalse(row.contains(secret));
  }

  @Test
  void repeatedFailuresBlockTheAccountForThatAddressOnly() throws Exception {
    TestUser user = newUser();
    for (int i = 0; i < 5; i++) {
      loginStatus(user, "wrong-password", 401);
    }

    call(POST, "/auth/login", null, credentials(user, PASSWORD))
        .andExpect(status().isTooManyRequests())
        .andExpect(header().string("Retry-After", "900"));
    loginStatus(newUser(), PASSWORD, 200);
  }

  private Tokens login(TestUser user) throws Exception {
    return tokens(
        call(POST, "/auth/login", null, credentials(user, PASSWORD))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString());
  }

  private Tokens refresh(Tokens tokens) throws Exception {
    return tokens(
        call(POST, "/auth/refresh", null, body(tokens.refresh()))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString());
  }

  private void refreshStatus(String token, int expected) throws Exception {
    call(POST, "/auth/refresh", null, body(token)).andExpect(status().is(expected));
  }

  private void loginStatus(TestUser user, String password, int expected) throws Exception {
    call(POST, "/auth/login", null, credentials(user, password)).andExpect(status().is(expected));
  }

  private static Tokens tokens(String json) {
    return new Tokens(JsonPath.read(json, "$.token"), JsonPath.read(json, "$.refreshToken"));
  }

  private static String body(String token) {
    return "{\"refreshToken\":\"%s\"}".formatted(token);
  }

  private static String credentials(TestUser user, String password) {
    return "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(user.email(), password);
  }
}
