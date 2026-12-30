package com.davidantasdev.nomismavault;

import com.davidantasdev.nomismavault.identity.internal.Role;
import com.davidantasdev.nomismavault.identity.internal.TokenService;
import com.davidantasdev.nomismavault.identity.internal.User;
import com.davidantasdev.nomismavault.identity.internal.UserRepository;
import com.davidantasdev.nomismavault.marketdata.internal.EconomicIndicatorProvider;
import com.davidantasdev.nomismavault.marketdata.internal.MarketDataProvider;
import com.jayway.jsonpath.JsonPath;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.support.TransactionTemplate;

/** Shared helpers for HTTP tests. External providers are always mocked. */
@AutoConfigureMockMvc
public abstract class ApiTestSupport extends PostgresIntegrationTest {

  protected static final String PASSWORD = "StrongPass123";

  @Autowired protected MockMvc mockMvc;
  @Autowired protected JdbcTemplate jdbcTemplate;
  @Autowired protected TransactionTemplate transactionTemplate;
  @Autowired protected UserRepository userRepository;
  @Autowired protected PasswordEncoder passwordEncoder;
  @Autowired protected TokenService tokenService;

  @MockitoBean protected MarketDataProvider marketDataProvider;
  @MockitoBean protected EconomicIndicatorProvider economicIndicatorProvider;

  protected record TestUser(long id, String email, String token) {}

  protected TestUser newUser() {
    return createUser(Role.USER);
  }

  protected TestUser newAdmin() {
    return createUser(Role.ADMIN);
  }

  protected static String unique(String prefix) {
    return prefix + System.nanoTime();
  }

  /** Sends a request to a path under {@code /api/v1}; token and body may be null. */
  protected ResultActions call(HttpMethod method, String path, String token, String body)
      throws Exception {
    var request = MockMvcRequestBuilders.request(method, "/api/v1" + path);
    if (token != null) {
      request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
    if (body != null) {
      request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
    return mockMvc.perform(request);
  }

  protected static long idOf(ResultActions result) throws Exception {
    Number id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    return id.longValue();
  }

  protected long newAsset(String price) throws Exception {
    String body =
        "{\"ticker\":\"%s\",\"name\":\"Test asset\",\"categoryId\":1,\"currentPrice\":%s}"
            .formatted(unique("T"), price);
    return idOf(call(HttpMethod.POST, "/assets", newAdmin().token(), body));
  }

  protected long newPortfolio(TestUser user) throws Exception {
    String body = "{\"name\":\"%s\"}".formatted(unique("Portfolio "));
    return idOf(call(HttpMethod.POST, "/me/portfolios", user.token(), body));
  }

  protected ResultActions trade(
      TestUser user,
      long portfolioId,
      long assetId,
      String type,
      String quantity,
      String price,
      String date,
      String fees)
      throws Exception {
    String body =
        """
        {"assetId":%d,"type":"%s","quantity":%s,"price":%s,
         "transactionDate":"%s","fees":%s}
        """
            .formatted(assetId, type, quantity, price, date, fees);
    return call(
        HttpMethod.POST, "/me/portfolios/" + portfolioId + "/transactions", user.token(), body);
  }

  /** Sends the request while the change is still uncommitted, then commits the change. */
  protected int whileUncommitted(Runnable change, Callable<Integer> request) throws Exception {
    try (var executor = Executors.newSingleThreadExecutor()) {
      var response =
          transactionTemplate.execute(
              transaction -> {
                change.run();
                var pending = executor.submit(request);
                awaitBlockedRequest();
                return pending;
              });
      return response.get(10, TimeUnit.SECONDS);
    }
  }

  private void awaitBlockedRequest() {
    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
    while (System.nanoTime() < deadline) {
      Integer blocked =
          jdbcTemplate.queryForObject(
              "select count(*) from pg_stat_activity where cardinality(pg_blocking_pids(pid)) > 0",
              Integer.class);
      if (blocked > 0) {
        return;
      }
      Thread.onSpinWait();
    }
    throw new IllegalStateException("The request never waited for the lock");
  }

  private TestUser createUser(Role role) {
    User user = new User();
    user.setName("Test " + role);
    user.setEmail(unique("user.") + "@example.com");
    user.setPassword(passwordEncoder.encode(PASSWORD));
    user.setRole(role);
    userRepository.save(user);
    return new TestUser(user.getId(), user.getEmail(), tokenService.generateToken(user));
  }
}
