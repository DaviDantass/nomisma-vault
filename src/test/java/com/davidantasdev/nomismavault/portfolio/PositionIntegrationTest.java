package com.davidantasdev.nomismavault.portfolio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import com.davidantasdev.nomismavault.portfolio.internal.PositionService;
import com.davidantasdev.nomismavault.shared.ClockConfig;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

class PositionIntegrationTest extends ApiTestSupport {

  @Autowired private PositionService positionService;

  private TestUser owner;
  private long portfolioId;
  private long assetId;

  @BeforeEach
  void setUp() throws Exception {
    owner = newUser();
    portfolioId = newPortfolio(owner);
    assetId = newAsset("10");
  }

  @Test
  void creatingAndDeletingReachTheSamePosition() throws Exception {
    buy("10", "10", "2026-01-10");
    trade("SELL", "5", "20", "2026-03-10", "3")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.totalAmount").value(97.0));
    buy("10", "40", "2026-02-10");
    assertPosition("15", "25");

    long extra = buy("1", "1", "2026-04-01");
    delete(extra).andExpect(status().isNoContent());
    assertPosition("15", "25");
  }

  @Test
  void rejectedChangesLeaveNoTrace() throws Exception {
    long purchase = buy("10", "10", "2026-01-10");
    trade("SELL", "10", "10", "2026-01-09", "0").andExpect(status().isBadRequest());
    trade("SELL", "4", "10", "2026-01-11", "0").andExpect(status().isCreated());
    delete(purchase).andExpect(status().isBadRequest());

    assertPosition("6", "10");
    assertEquals(2, count("transactions"));
    assertEquals(2, count("financial_audit_logs"));
  }

  @Test
  void acceptsTodayAndRejectsTheFuture() throws Exception {
    LocalDate today = LocalDate.now(ZoneId.of(ClockConfig.BUSINESS_ZONE));
    trade("BUY", "1", "10", today.toString(), "0").andExpect(status().isCreated());
    trade("BUY", "1", "10", today.plusDays(1).toString(), "0").andExpect(status().isBadRequest());
  }

  @Test
  void acceptsSmallCryptoQuantitiesButNotMoreThanEightDecimals() throws Exception {
    buy("0.001", "500000", "2026-01-10");
    assertPosition("0.001", "500000");
    trade("BUY", "0.000000001", "500000", "2026-01-10", "0").andExpect(status().isBadRequest());
  }

  @Test
  void simultaneousFirstPurchasesAreAllRecorded() throws Exception {
    List<Callable<Integer>> requests = new ArrayList<>();
    for (int i = 0; i < 8; i++) {
      requests.add(
          () -> trade("BUY", "1", "10", "2026-01-10", "0").andReturn().getResponse().getStatus());
    }
    try (var executor = Executors.newFixedThreadPool(8)) {
      for (var response : executor.invokeAll(requests)) {
        assertEquals(201, response.get());
      }
    }
    assertPosition("8", "10");
  }

  @Test
  void rebuildFixesStoredPositionsAndKeepsInvalidHistoriesForReview() throws Exception {
    buy("10", "10", "2026-01-10");
    jdbcTemplate.update(
        "update investments set average_price = 99 where portfolio_id = ?", portfolioId);

    assertEquals(0, positionService.rebuild(portfolioId));
    assertEquals(0, positionService.rebuild(portfolioId));
    assertPosition("10", "10");

    jdbcTemplate.update("update transactions set type = 'SELL' where asset_id = ?", assetId);
    assertEquals(1, positionService.rebuild(portfolioId));
    assertPosition("10", "10");
    assertEquals(1, count("transactions"));
  }

  private long buy(String quantity, String price, String date) throws Exception {
    return idOf(trade("BUY", quantity, price, date, "0").andExpect(status().isCreated()));
  }

  private ResultActions trade(String type, String quantity, String price, String date, String fees)
      throws Exception {
    return trade(owner, portfolioId, assetId, type, quantity, price, date, fees);
  }

  private ResultActions delete(long transactionId) throws Exception {
    return call(
        DELETE,
        "/me/portfolios/" + portfolioId + "/transactions/" + transactionId,
        owner.token(),
        null);
  }

  private int count(String table) {
    return jdbcTemplate.queryForObject(
        "select count(*) from " + table + " where portfolio_id = ?", Integer.class, portfolioId);
  }

  private void assertPosition(String quantity, String averagePrice) {
    var row =
        jdbcTemplate.queryForMap(
            "select quantity, average_price from investments where portfolio_id = ?", portfolioId);
    assertEquals(0, new BigDecimal(quantity).compareTo((BigDecimal) row.get("quantity")));
    assertEquals(0, new BigDecimal(averagePrice).compareTo((BigDecimal) row.get("average_price")));
  }
}
