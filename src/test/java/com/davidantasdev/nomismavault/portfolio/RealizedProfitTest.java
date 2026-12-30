package com.davidantasdev.nomismavault.portfolio;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RealizedProfitTest extends ApiTestSupport {

  private TestUser user;
  private long portfolioId;
  private long assetId;

  @BeforeEach
  void setUp() throws Exception {
    user = newUser();
    portfolioId = newPortfolio(user);
    assetId = newAsset("10");
  }

  @Test
  void partialAndFullSalesCountEachFeeOnce() throws Exception {
    trade("BUY", "10", "10", "2026-01-10", "5");
    trade("SELL", "4", "20", "2026-02-10", "2");
    trade("SELL", "6", "5", "2026-03-10", "1");

    // Cost per unit is (100 + 5) / 10 = 10.50.
    realized("")
        .andExpect(jsonPath("$.assets[0].sales[0].proceeds").value(78.0))
        .andExpect(jsonPath("$.assets[0].sales[0].cost").value(42.0))
        .andExpect(jsonPath("$.assets[0].sales[0].profit").value(36.0))
        .andExpect(jsonPath("$.assets[0].sales[1].profit").value(-34.0))
        .andExpect(jsonPath("$.assets[0].closed").value(true))
        .andExpect(jsonPath("$.profit").value(2.0));
  }

  @Test
  void partialSalesAddUpToTheExactCost() throws Exception {
    trade("BUY", "3", "10", "2026-01-10", "0.01");
    for (String date : new String[] {"2026-02-10", "2026-02-11", "2026-02-12"}) {
      trade("SELL", "1", "10", date, "0");
    }

    realized("")
        .andExpect(jsonPath("$.cost").value(30.01))
        .andExpect(jsonPath("$.profit").value(-0.01));
  }

  @Test
  void anInvalidHistoryIsReportedWithoutHidingOtherAssets() throws Exception {
    trade("BUY", "10", "10", "2026-01-10", "0");
    trade("SELL", "5", "10", "2026-03-01", "0");
    jdbcTemplate.update(
        "insert into asset_splits (asset_id, effective_date, old_shares, new_shares) values (?, '2026-02-01', 10, 1)",
        assetId);
    assetId = newAsset("10");
    trade("BUY", "1", "10", "2026-01-10", "0");
    trade("SELL", "1", "15", "2026-02-10", "0");

    realized("")
        .andExpect(jsonPath("$.profit").value(5.0))
        .andExpect(jsonPath("$.assets.length()").value(1))
        .andExpect(jsonPath("$.invalidAssets.length()").value(1));
  }

  @Test
  void aBackdatedPurchaseChangesLaterResults() throws Exception {
    trade("BUY", "10", "40", "2026-02-10", "0");
    trade("SELL", "5", "40", "2026-03-10", "0");
    realized("").andExpect(jsonPath("$.profit").value(0.0));

    trade("BUY", "10", "10", "2026-01-10", "0");

    realized("").andExpect(jsonPath("$.profit").value(75.0));
  }

  @Test
  void filtersByPeriodAndClosedPositions() throws Exception {
    trade("BUY", "10", "10", "2026-01-10", "0");
    trade("SELL", "2", "15", "2026-02-10", "0");
    trade("SELL", "2", "20", "2026-03-10", "0");

    realized("?from=2026-03-01&to=2026-03-31").andExpect(jsonPath("$.profit").value(20.0));
    realized("?closedOnly=true").andExpect(jsonPath("$.assets").isEmpty());
    call(GET, "/me/portfolios/" + portfolioId + "/realized-profit", newUser().token(), null)
        .andExpect(status().isNotFound());
  }

  private void trade(String type, String quantity, String price, String date, String fees)
      throws Exception {
    trade(user, portfolioId, assetId, type, quantity, price, date, fees)
        .andExpect(status().isCreated());
  }

  private org.springframework.test.web.servlet.ResultActions realized(String query)
      throws Exception {
    return call(
            GET, "/me/portfolios/" + portfolioId + "/realized-profit" + query, user.token(), null)
        .andExpect(status().isOk());
  }
}
