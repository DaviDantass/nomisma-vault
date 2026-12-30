package com.davidantasdev.nomismavault.portfolio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import com.davidantasdev.nomismavault.analytics.internal.PortfolioSnapshotService;
import com.davidantasdev.nomismavault.marketdata.ClosingPricesUpdated;
import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.support.TransactionTemplate;

class HistoryPreservationTest extends ApiTestSupport {

  @Autowired private PortfolioSnapshotService snapshotService;
  @Autowired private TransactionTemplate transactionTemplate;

  private TestUser owner;
  private long portfolioId;
  private long assetId;

  @BeforeEach
  void setUp() throws Exception {
    owner = newUser();
    portfolioId = newPortfolio(owner);
    assetId = newAsset("10");
    trade(owner, portfolioId, assetId, "BUY", "10", "10", "2026-01-10", "0")
        .andExpect(status().isCreated());
  }

  @Test
  void archivingHidesThePortfolioButKeepsItsHistory() throws Exception {
    String portfolio = "/me/portfolios/" + portfolioId;
    call(DELETE, portfolio, owner.token(), null).andExpect(status().isNoContent());

    call(GET, portfolio, owner.token(), null).andExpect(status().isNotFound());
    call(GET, "/me/portfolios", owner.token(), null)
        .andExpect(jsonPath("$.totalElements").value(0));
    call(GET, "/me/dashboard", owner.token(), null)
        .andExpect(jsonPath("$.portfoliosCount").value(0));
    trade(owner, portfolioId, assetId, "BUY", "1", "10", "2026-01-11", "0")
        .andExpect(status().isNotFound());
    snapshotService.on(new ClosingPricesUpdated(LocalDate.now()));

    assertEquals(0, count("portfolio_snapshots"));
    assertEquals(1, count("transactions"));
    assertEquals(1, count("investments"));
    call(GET, "/me/audit", owner.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(2))
        .andExpect(jsonPath("$.content[0].action").value("PORTFOLIO_ARCHIVED"))
        .andExpect(jsonPath("$.content[1].action").value("TRANSACTION_CREATED"));
    call(GET, "/me/audit", newUser().token(), null).andExpect(jsonPath("$.totalElements").value(0));
  }

  @Test
  void anArchivedPortfolioReleasesItsName() throws Exception {
    String body = "{\"name\":\"Reusable\"}";
    long first = idOf(call(POST, "/me/portfolios", owner.token(), body));
    call(POST, "/me/portfolios", owner.token(), body).andExpect(status().isConflict());
    call(DELETE, "/me/portfolios/" + first, owner.token(), null).andExpect(status().isNoContent());
    call(POST, "/me/portfolios", owner.token(), body).andExpect(status().isCreated());
  }

  @Test
  void deletingAnAccountErasesPersonalDataAndKeepsTransactions() throws Exception {
    jdbcTemplate.update(
        "update transactions set notes = 'personal' where portfolio_id = ?", portfolioId);
    String alert = "{\"assetId\":%d,\"targetPrice\":20,\"condition\":\"ABOVE\"}".formatted(assetId);
    call(POST, "/me/alerts", owner.token(), alert).andExpect(status().isCreated());

    call(DELETE, "/me", owner.token(), null).andExpect(status().isNoContent());

    call(GET, "/me", owner.token(), null).andExpect(status().isUnauthorized());
    String login = "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(owner.email(), PASSWORD);
    call(POST, "/auth/login", null, login).andExpect(status().isUnauthorized());

    var user = jdbcTemplate.queryForMap("select * from users where id = ?", owner.id());
    assertEquals("Conta excluída", user.get("name"));
    assertTrue(user.get("email").toString().endsWith("@deleted.invalid"));
    assertEquals(1, count("transactions"));
    assertEquals(
        0,
        jdbcTemplate.queryForObject(
            "select count(*) from transactions where portfolio_id = ? and notes is not null",
            Integer.class,
            portfolioId));
    assertEquals(
        0,
        jdbcTemplate.queryForObject(
            "select count(*) from price_alerts where user_id = ?", Integer.class, owner.id()));
  }

  @Test
  void nobodyCanBlockADeletionByRegisteringThePlaceholderEmail() throws Exception {
    String body =
        "{\"name\":\"x\",\"email\":\"deleted-%d@deleted.invalid\",\"password\":\"%s\"}"
            .formatted(owner.id(), PASSWORD);
    call(POST, "/auth/register", null, body).andExpect(status().isCreated());

    call(DELETE, "/me", owner.token(), null).andExpect(status().isNoContent());
  }

  @Test
  void renamingDuringArchivingCannotBringThePortfolioBack() throws Exception {
    int response =
        whilePortfolioIsLocked(
            "update portfolios set archived_at = now() where id = ?",
            () ->
                call(PUT, "/me/portfolios/" + portfolioId, owner.token(), "{\"name\":\"Late\"}")
                    .andReturn()
                    .getResponse()
                    .getStatus());

    assertEquals(404, response);
    assertNotNull(
        jdbcTemplate
            .queryForMap("select archived_at from portfolios where id = ?", portfolioId)
            .get("archived_at"));
  }

  @Test
  void accountDeletionAlsoClearsNotesOfATradeInProgress() throws Exception {
    int response =
        whilePortfolioIsLocked(
            """
            insert into transactions
              (portfolio_id, asset_id, type, quantity, price, total_amount, transaction_date, notes)
            select portfolio_id, asset_id, 'BUY', 1, 1, 1, transaction_date, 'personal'
            from transactions where portfolio_id = ?
            """,
            () -> call(DELETE, "/me", owner.token(), null).andReturn().getResponse().getStatus());

    assertEquals(204, response);
    assertEquals(2, count("transactions"));
    assertEquals(
        0,
        jdbcTemplate.queryForObject(
            "select count(*) from transactions where portfolio_id = ? and notes is not null",
            Integer.class,
            portfolioId));
  }

  /** Starts the request while another transaction holds the portfolio, then commits it. */
  private int whilePortfolioIsLocked(String change, Callable<Integer> request) throws Exception {
    try (var executor = Executors.newSingleThreadExecutor()) {
      var response =
          transactionTemplate.execute(
              transaction -> {
                jdbcTemplate.queryForMap(
                    "select id from portfolios where id = ? for update", portfolioId);
                jdbcTemplate.update(change, portfolioId);
                var pending = executor.submit(request);
                awaitBlockedRequest();
                return pending;
              });
      return response.get(10, TimeUnit.SECONDS);
    }
  }

  /** Waits until PostgreSQL reports a session blocked by a lock, instead of guessing a delay. */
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

  @Test
  void theAuditTrailCannotBeChanged() {
    assertThrows(
        DataAccessException.class,
        () ->
            jdbcTemplate.update(
                "delete from financial_audit_logs where portfolio_id = ?", portfolioId));
    assertThrows(
        DataAccessException.class,
        () ->
            jdbcTemplate.update(
                "update financial_audit_logs set action = 'X' where portfolio_id = ?",
                portfolioId));
  }

  private int count(String table) {
    return jdbcTemplate.queryForObject(
        "select count(*) from " + table + " where portfolio_id = ?", Integer.class, portfolioId);
  }
}
