package com.davidantasdev.nomismavault.marketdata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.PriceRecorder;
import com.davidantasdev.nomismavault.catalog.internal.AssetRepository;
import com.davidantasdev.nomismavault.marketdata.internal.PriceUpdateScheduler;
import com.davidantasdev.nomismavault.marketdata.internal.PriceUpdateService;
import com.davidantasdev.nomismavault.shared.MarketDataRateLimitException;
import com.davidantasdev.nomismavault.shared.MarketDataUnavailableException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class PriceUpdateIntegrationTest extends ApiTestSupport {

  @Autowired private PriceUpdateService priceUpdateService;
  @Autowired private PriceRecorder priceRecorder;
  @Autowired private PriceUpdateScheduler scheduler;
  @Autowired private AssetRepository assetRepository;

  @Test
  void reachedAlertsTriggerExactlyOnce() throws Exception {
    TestUser user = newUser();
    long assetId = newAsset("10");
    long above = newAlert(user, assetId, "ABOVE", "50");
    long below = newAlert(user, assetId, "BELOW", "50");
    long distant = newAlert(user, assetId, "ABOVE", "51");

    priceRecorder.record(assetId, new BigDecimal("50"));
    Map<String, Object> first = alert(above);
    priceRecorder.record(assetId, new BigDecimal("50"));

    assertFalse((Boolean) first.get("is_active"));
    assertNotNull(first.get("triggered_at"));
    assertEquals(first.get("triggered_at"), alert(above).get("triggered_at"));
    assertFalse((Boolean) alert(below).get("is_active"));
    assertTrue((Boolean) alert(distant).get("is_active"));
  }

  @Test
  void theScheduledJobTriggersAlerts() throws Exception {
    long assetId = newAsset("10");
    long alertId = newAlert(newUser(), assetId, "ABOVE", "20");
    // Never attempted, so this asset is always inside the per-run limit.
    jdbcTemplate.update("update assets set last_quote_attempt_at = now() where id <> ?", assetId);
    quote(asset(assetId), "25");

    scheduler.updatePricesWithActiveAlerts();

    assertFalse((Boolean) alert(alertId).get("is_active"));
  }

  @Test
  void anAlertFailureKeepsThePrice() throws Exception {
    long assetId = newAsset("10");
    long alertId = newAlert(newUser(), assetId, "ABOVE", "20");
    jdbcTemplate.execute(
        """
        create function fail_alert() returns trigger language plpgsql
        as 'begin raise exception ''broken alert''; end'
        """);
    jdbcTemplate.execute(
        "create trigger fail_alert before update on price_alerts for each row when (old.id = "
            + alertId
            + ") execute function fail_alert()");
    try {
      priceRecorder.record(assetId, new BigDecimal("25"));
    } finally {
      jdbcTemplate.execute("drop function fail_alert() cascade");
    }

    assertEquals(0, new BigDecimal("25").compareTo(asset(assetId).getCurrentPrice()));
    assertTrue((Boolean) alert(alertId).get("is_active"));
    priceRecorder.record(assetId, new BigDecimal("25"));
    assertFalse((Boolean) alert(alertId).get("is_active"));
  }

  @Test
  void closingPricesProduceOneSnapshotWithTheNewPrice() throws Exception {
    TestUser user = newUser();
    long assetId = newAsset("10");
    long portfolioId = newPortfolio(user);
    trade(user, portfolioId, assetId, "BUY", "2", "10", "2026-01-05", "0")
        .andExpect(status().isCreated());
    jdbcTemplate.update("update assets set last_quote_attempt_at = now() where id <> ?", assetId);
    quote(asset(assetId), "15");

    scheduler.updateClosingPrices();
    scheduler.updateClosingPrices();

    var values =
        jdbcTemplate.queryForList(
            "select current_value from portfolio_snapshots where portfolio_id = ?",
            BigDecimal.class,
            portfolioId);
    assertEquals(1, values.size());
    assertEquals(0, new BigDecimal("30").compareTo(values.getFirst()));
  }

  @Test
  void aPriceInformedByTheAdminAlsoTriggersAlerts() throws Exception {
    long assetId = newAsset("10");
    long alertId = newAlert(newUser(), assetId, "ABOVE", "20");
    String body =
        "{\"ticker\":\"%s\",\"name\":\"Bond\",\"categoryId\":1,\"currentPrice\":21}"
            .formatted(asset(assetId).getTicker());

    call(PUT, "/assets/" + assetId, newAdmin().token(), body)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.currentPrice").value(21));

    assertFalse((Boolean) alert(alertId).get("is_active"));
  }

  @Test
  void oneFailureDoesNotStopTheOthersButAnExhaustedQuotaDoes() throws Exception {
    Asset failing = asset(newAsset("1"));
    Asset healthy = asset(newAsset("1"));
    Asset limited = asset(newAsset("1"));
    Asset skipped = asset(newAsset("1"));
    when(marketDataProvider.getQuote(failing.getTicker()))
        .thenThrow(new MarketDataUnavailableException("down", null));
    quote(healthy, "2");
    when(marketDataProvider.getQuote(limited.getTicker()))
        .thenThrow(new MarketDataRateLimitException("limit", null));

    priceUpdateService.update(List.of(failing, healthy, limited, skipped), 10);

    assertEquals(0, new BigDecimal("2").compareTo(asset(healthy.getId()).getCurrentPrice()));
    verify(marketDataProvider, never()).getQuote(skipped.getTicker());
  }

  @Test
  void theLimitPrefersTheOldestAttempts() throws Exception {
    Asset recent = asset(newAsset("1"));
    Asset old = asset(newAsset("1"));
    recent.setLastQuoteAttemptAt(LocalDateTime.of(2026, 1, 2, 0, 0));
    old.setLastQuoteAttemptAt(LocalDateTime.of(2026, 1, 1, 0, 0));
    quote(old, "3");

    priceUpdateService.update(List.of(recent, old), 1);

    assertEquals(0, new BigDecimal("3").compareTo(asset(old.getId()).getCurrentPrice()));
    verify(marketDataProvider, never()).getQuote(recent.getTicker());
  }

  @Test
  void anAssetWithoutQuotesDoesNotBlockTheQueue() throws Exception {
    long unquotable = newAsset("1");
    long healthy = newAsset("1");
    when(marketDataProvider.getQuote(asset(unquotable).getTicker()))
        .thenThrow(new MarketDataUnavailableException("no quote", null));
    quote(asset(healthy), "2");

    for (int run = 0; run < 2; run++) {
      priceUpdateService.update(List.of(asset(unquotable), asset(healthy)), 1);
    }

    assertEquals(0, new BigDecimal("2").compareTo(asset(healthy).getCurrentPrice()));
  }

  @Test
  void historyKeepsTheLastPriceOfEachDayAndIsReadable() throws Exception {
    long assetId = newAsset("10");
    jdbcTemplate.update(
        "insert into price_history (asset_id, price, date) values (?, 9, '2026-01-05')", assetId);
    priceRecorder.record(assetId, new BigDecimal("11"));
    priceRecorder.record(assetId, new BigDecimal("12"));
    String token = newUser().token();
    String path = "/assets/" + assetId + "/price-history";

    call(GET, path, token, null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(2))
        .andExpect(jsonPath("$.content[0].price").value(12))
        .andExpect(jsonPath("$.content[1].price").value(9))
        .andExpect(jsonPath("$.content[0].assetId").value(assetId));
    call(GET, path + "?from=2026-01-01&to=2026-01-31", token, null)
        .andExpect(jsonPath("$.totalElements").value(1));
    call(GET, "/assets/999999999/price-history", token, null).andExpect(status().isNotFound());
  }

  private void quote(Asset asset, String price) {
    when(marketDataProvider.getQuote(asset.getTicker()))
        .thenReturn(
            new AssetQuoteDTO(
                asset.getTicker(),
                new BigDecimal(price),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                LocalDateTime.now()));
  }

  private Asset asset(long id) {
    return assetRepository.findById(id).orElseThrow();
  }

  private long newAlert(TestUser user, long assetId, String condition, String target)
      throws Exception {
    String body =
        "{\"assetId\":%d,\"targetPrice\":%s,\"condition\":\"%s\"}"
            .formatted(assetId, target, condition);
    return idOf(call(POST, "/me/alerts", user.token(), body).andExpect(status().isCreated()));
  }

  private Map<String, Object> alert(long id) {
    return jdbcTemplate.queryForMap("select * from price_alerts where id = ?", id);
  }
}
