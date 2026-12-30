package com.davidantasdev.nomismavault.analytics;

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PerformanceTest extends ApiTestSupport {

  private TestUser user;
  private long portfolioId;
  private long assetId;

  @BeforeEach
  void setUp() throws Exception {
    user = newUser();
    portfolioId = newPortfolio(user);
    assetId = newAsset("10");
    trade(user, portfolioId, assetId, "BUY", "10", "10", "2025-01-01", "0")
        .andExpect(status().isCreated());
    jdbcTemplate.update(
        "insert into price_history (asset_id, price, date) values (?, 10, '2024-12-31'), (?, 12, '2025-12-31'), (?, 15, '2026-06-30')",
        assetId,
        assetId,
        assetId);
  }

  @Test
  void reportsReturnsForThePeriod() throws Exception {
    // From 2025-01-01 to 2026-01-01 is exactly 365 days, so both returns agree.
    performance("?to=2026-01-01")
        .andExpect(jsonPath("$.invested").value(100.0))
        .andExpect(jsonPath("$.endValue").value(120.0))
        .andExpect(jsonPath("$.gain").value(20.0))
        .andExpect(jsonPath("$.timeWeightedReturnPercent").value(20.0))
        .andExpect(jsonPath("$.annualReturnPercent").value(closeTo(20.0, 0.01)));
    performance("?from=2026-01-01&to=2026-06-30")
        .andExpect(jsonPath("$.startValue").value(120.0))
        .andExpect(jsonPath("$.gain").value(30.0))
        .andExpect(jsonPath("$.timeWeightedReturnPercent").value(25.0))
        .andExpect(jsonPath("$.estimatedAssets").isEmpty());
  }

  @Test
  void comparesWithCdiAndInflation() throws Exception {
    jdbcTemplate.update("delete from economic_index_values");
    jdbcTemplate.update(
        "insert into economic_index_values values ('12', '2025-01-01', 10), ('433', '2025-01-01', 5)");
    try {
      jdbcTemplate.update(
          "insert into price_history (asset_id, price, date) values (?, 12.6, '2025-01-31')",
          assetId);

      performance("?to=2025-06-30")
          .andExpect(jsonPath("$.ipca.coveredUntil").value("2025-01-31"))
          .andExpect(jsonPath("$.realReturnPercent").value(20.0));
      performance("?to=2025-02-01")
          .andExpect(jsonPath("$.timeWeightedReturnPercent").value(26.0))
          .andExpect(jsonPath("$.cdi.percent").value(10.0))
          .andExpect(jsonPath("$.cdi.coveredUntil").value("2025-01-01"))
          .andExpect(jsonPath("$.ipca.percent").value(5.0))
          .andExpect(jsonPath("$.realReturnPercent").value(20.0));
    } finally {
      jdbcTemplate.update("delete from economic_index_values");
    }
  }

  @Test
  void explainsAMissingAnnualReturn() throws Exception {
    performance("?to=2025-01-01")
        .andExpect(jsonPath("$.annualReturnPercent").isEmpty())
        .andExpect(jsonPath("$.annualReturnUnavailableReason").isNotEmpty())
        .andExpect(jsonPath("$.estimatedAssets", hasSize(1)));

    portfolioId = newPortfolio(user);
    performance("")
        .andExpect(jsonPath("$.endValue").value(0.0))
        .andExpect(jsonPath("$.timeWeightedReturnPercent").isEmpty());
  }

  @Test
  void evolutionListsSnapshotsOfTheOwnerOnly() throws Exception {
    jdbcTemplate.update(
        "insert into portfolio_snapshots (portfolio_id, total_invested, current_value, profit_loss, profit_loss_percent, snapshot_date) values (?, 100, 110, 10, 10, '2025-02-01'), (?, 100, 120, 20, 20, '2025-03-01')",
        portfolioId,
        portfolioId);
    String path = "/me/portfolios/" + portfolioId;

    call(GET, path + "/evolution?from=2025-01-01&to=2025-02-15", user.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].currentValue").value(110.0));
    for (String resource : new String[] {"/evolution", "/performance"}) {
      call(GET, path + resource, newUser().token(), null).andExpect(status().isNotFound());
    }
  }

  private org.springframework.test.web.servlet.ResultActions performance(String query)
      throws Exception {
    return call(GET, "/me/portfolios/" + portfolioId + "/performance" + query, user.token(), null)
        .andExpect(status().isOk());
  }
}
