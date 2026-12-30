package com.davidantasdev.nomismavault.portfolio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class SplitTest extends ApiTestSupport {

  private static final String ONE_TO_TEN =
      "{\"effectiveDate\":\"2026-02-01\",\"oldShares\":1,\"newShares\":10}";

  private String admin;
  private long assetId;

  @BeforeEach
  void setUp() throws Exception {
    admin = newAdmin().token();
    assetId = newAsset("100");
    jdbcTemplate.update("update assets set last_update = '2026-01-15' where id = ?", assetId);
  }

  @Test
  void lateRegistrationRebuildsEveryPortfolioAndRemovalRestoresThem() throws Exception {
    TestUser first = newUser();
    TestUser second = newUser();
    long firstPortfolio = buy(first, "10", "2026-01-10");
    long secondPortfolio = buy(second, "4", "2026-01-12");
    long alertId = alertAt(first, "120");
    jdbcTemplate.update("update price_alerts set created_at = '2026-01-15' where id = ?", alertId);

    long splitId = idOf(split(ONE_TO_TEN).andExpect(status().isCreated()));

    assertPosition(first, firstPortfolio, 100, 10);
    assertPosition(second, secondPortfolio, 40, 10);
    assertEquals(0, new BigDecimal("10").compareTo(value("assets", "current_price", assetId)));
    assertEquals(0, new BigDecimal("12").compareTo(value("price_alerts", "target_price", alertId)));

    split(ONE_TO_TEN).andExpect(status().isConflict());
    assertPosition(first, firstPortfolio, 100, 10);

    call(DELETE, "/assets/" + assetId + "/splits/" + splitId, admin, null)
        .andExpect(status().isNoContent());
    assertPosition(first, firstPortfolio, 10, 100);
    assertEquals(0, new BigDecimal("100").compareTo(value("assets", "current_price", assetId)));
    assertEquals(
        0, new BigDecimal("120").compareTo(value("price_alerts", "target_price", alertId)));
  }

  @Test
  void oneInvalidHistoryDoesNotBlockTheOthers() throws Exception {
    TestUser invalid = newUser();
    long invalidPortfolio = buy(invalid, "10", "2026-01-10");
    trade(invalid, invalidPortfolio, assetId, "SELL", "5", "100", "2026-03-01", "0")
        .andExpect(status().isCreated());
    TestUser valid = newUser();
    long validPortfolio = buy(valid, "10", "2026-01-10");

    split("{\"effectiveDate\":\"2026-02-01\",\"oldShares\":10,\"newShares\":1}")
        .andExpect(status().isCreated());

    assertPosition(valid, validPortfolio, 1, 1000);
    assertPosition(invalid, invalidPortfolio, 5, 100);
  }

  @Test
  void aFirstPurchaseInProgressIsNotMissed() throws Exception {
    long portfolioId = newPortfolio(newUser());
    int response =
        whileUncommitted(
            () -> {
              jdbcTemplate.queryForMap("select id from assets where id = ? for share", assetId);
              jdbcTemplate.update(
                  """
                  insert into transactions
                    (portfolio_id, asset_id, type, quantity, price, total_amount, transaction_date)
                  values (?, ?, 'BUY', 10, 100, 1000, '2026-01-10')
                  """,
                  portfolioId,
                  assetId);
            },
            () -> split(ONE_TO_TEN).andReturn().getResponse().getStatus());

    assertEquals(201, response);
    assertEquals(
        0,
        new BigDecimal("100")
            .compareTo(
                jdbcTemplate.queryForObject(
                    "select quantity from investments where portfolio_id = ?",
                    BigDecimal.class,
                    portfolioId)));
  }

  @Test
  void rejectsInvalidSplitsAndCommonUsers() throws Exception {
    split("{\"effectiveDate\":\"2999-01-01\",\"oldShares\":1,\"newShares\":2}")
        .andExpect(status().isBadRequest());
    split("{\"effectiveDate\":\"2026-01-01\",\"oldShares\":2,\"newShares\":2}")
        .andExpect(status().isBadRequest());
    split("{\"effectiveDate\":\"2026-01-01\",\"newShares\":2}").andExpect(status().isBadRequest());
    call(POST, "/assets/" + assetId + "/splits", newUser().token(), ONE_TO_TEN)
        .andExpect(status().isForbidden());
  }

  private long buy(TestUser user, String quantity, String date) throws Exception {
    long portfolioId = newPortfolio(user);
    trade(user, portfolioId, assetId, "BUY", quantity, "100", date, "0")
        .andExpect(status().isCreated());
    return portfolioId;
  }

  private long alertAt(TestUser user, String target) throws Exception {
    String body =
        "{\"assetId\":%d,\"targetPrice\":%s,\"condition\":\"ABOVE\"}".formatted(assetId, target);
    return idOf(call(POST, "/me/alerts", user.token(), body));
  }

  private ResultActions split(String body) throws Exception {
    return call(POST, "/assets/" + assetId + "/splits", admin, body);
  }

  private BigDecimal value(String table, String column, long id) {
    return jdbcTemplate.queryForObject(
        "select " + column + " from " + table + " where id = ?", BigDecimal.class, id);
  }

  private void assertPosition(TestUser user, long portfolioId, int quantity, int averagePrice)
      throws Exception {
    call(GET, "/me/portfolios/" + portfolioId + "/investments", user.token(), null)
        .andExpect(jsonPath("$.content[0].quantity").value(quantity))
        .andExpect(jsonPath("$.content[0].averagePrice").value(averagePrice));
  }
}
