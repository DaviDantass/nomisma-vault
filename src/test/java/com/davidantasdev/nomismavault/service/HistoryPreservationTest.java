package com.davidantasdev.nomismavault.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

class HistoryPreservationTest extends ApiTestSupport {

  @Autowired private PortfolioSnapshotService snapshotService;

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
    snapshotService.captureDailySnapshots();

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
    assertEquals("deleted-" + owner.id() + "@deleted.invalid", user.get("email"));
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
