package com.davidantasdev.nomismavault.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;

class CatalogProtectionTest extends ApiTestSupport {

  @Test
  void regularUsersCanReadButNeverChangeTheCatalog() throws Exception {
    TestUser user = newUser();
    long assetId = newAsset("10");
    String asset = "{\"ticker\":\"HACK\",\"name\":\"x\",\"categoryId\":1,\"currentPrice\":999999}";
    String category = "{\"name\":\"Hack\",\"riskLevel\":\"LOW\"}";

    for (HttpMethod method : List.of(POST, PUT, DELETE)) {
      String suffix = method == POST ? "" : "/" + assetId;
      call(method, "/assets" + suffix, user.token(), asset)
          .andExpect(status().isForbidden())
          .andExpect(jsonPath("$.status").value(403));
      call(method, "/categories" + (method == POST ? "" : "/1"), user.token(), category)
          .andExpect(status().isForbidden());
    }
    call(GET, "/assets/" + assetId, user.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.currentPrice").value(10.0));
  }

  @Test
  void deletingAnAssetInUseOnlyDeactivatesItAndStillAllowsSelling() throws Exception {
    TestUser owner = newUser();
    TestUser admin = newAdmin();
    long assetId = newAsset("10");
    long portfolioId = newPortfolio(owner);
    trade(owner, portfolioId, assetId, "BUY", "10", "10", "2026-01-10", "0")
        .andExpect(status().isCreated());

    call(DELETE, "/assets/" + assetId, admin.token(), null).andExpect(status().isNoContent());

    call(GET, "/assets/" + assetId, owner.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.active").value(false));
    assertEquals(1, transactionsOf(assetId));
    trade(owner, portfolioId, assetId, "BUY", "1", "10", "2026-02-10", "0")
        .andExpect(status().isBadRequest());
    trade(owner, portfolioId, assetId, "SELL", "4", "12", "2026-02-10", "0")
        .andExpect(status().isCreated());
  }

  @Test
  void theDatabaseItselfRefusesToDeleteAReferencedAsset() throws Exception {
    TestUser owner = newUser();
    long assetId = newAsset("10");
    trade(owner, newPortfolio(owner), assetId, "BUY", "1", "10", "2026-01-10", "0")
        .andExpect(status().isCreated());

    assertThrows(
        DataIntegrityViolationException.class,
        () -> jdbcTemplate.update("delete from assets where id = ?", assetId));
    assertEquals(1, transactionsOf(assetId));
  }

  @Test
  void unusedAssetsAreReallyDeletedAndCategoriesInUseAreKept() throws Exception {
    TestUser admin = newAdmin();
    long assetId = newAsset("10");

    call(DELETE, "/categories/1", admin.token(), null).andExpect(status().isBadRequest());
    call(DELETE, "/assets/" + assetId, admin.token(), null).andExpect(status().isNoContent());
    call(GET, "/assets/" + assetId, admin.token(), null).andExpect(status().isNotFound());
  }

  private int transactionsOf(long assetId) {
    return jdbcTemplate.queryForObject(
        "select count(*) from transactions where asset_id = ?", Integer.class, assetId);
  }
}
