package com.davidantasdev.nomismavault.portfolio;

import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class IncomeTest extends ApiTestSupport {

  private TestUser user;
  private String portfolio;
  private long assetId;

  @BeforeEach
  void setUp() throws Exception {
    user = newUser();
    long portfolioId = newPortfolio(user);
    portfolio = "/me/portfolios/" + portfolioId;
    assetId = newAsset("10");
    trade(user, portfolioId, assetId, "BUY", "10", "10", "2026-01-10", "0")
        .andExpect(status().isCreated());
  }

  @Test
  void netIsGrossMinusTaxAndThePositionIsUntouched() throws Exception {
    income("DIVIDEND", "30.00", "0", "2026-02-15").andExpect(jsonPath("$.netAmount").value(30.0));
    income("JCP", "20.00", "3.00", "2026-02-20").andExpect(jsonPath("$.netAmount").value(17.0));
    income("JCP", "10.00", "1.50", "2026-03-20").andExpect(status().isCreated());

    call(GET, portfolio + "/incomes/summary", user.token(), null)
        .andExpect(jsonPath("$.grossAmount").value(60.0))
        .andExpect(jsonPath("$.taxWithheld").value(4.5))
        .andExpect(jsonPath("$.netAmount").value(55.5))
        .andExpect(jsonPath("$.months[0].month").value("2026-02"))
        .andExpect(jsonPath("$.months[0].netAmount").value(47.0))
        .andExpect(jsonPath("$.assets[0].netAmount").value(55.5));
    call(GET, portfolio + "/incomes/summary?from=2026-03-01", user.token(), null)
        .andExpect(jsonPath("$.netAmount").value(8.5));
    call(GET, portfolio + "/investments", user.token(), null)
        .andExpect(jsonPath("$.content[0].quantity").value(10))
        .andExpect(jsonPath("$.content[0].averagePrice").value(10));
  }

  @Test
  void rejectsInvalidIncome() throws Exception {
    income("JCP", "10", "11", "2026-02-15").andExpect(status().isBadRequest());
    income("JCP", "0", "0", "2026-02-15").andExpect(status().isBadRequest());
    income("JCP", "10.001", "0", "2026-02-15").andExpect(status().isBadRequest());
    income("JCP", "10", "0", "2999-01-01").andExpect(status().isBadRequest());
    assetId = newAsset("10");
    income("JCP", "10", "0", "2026-02-15").andExpect(status().isBadRequest());
  }

  @Test
  void onlyTheOwnerCanSeeOrChangeIncome() throws Exception {
    long id = idOf(income("DIVIDEND", "30", "0", "2026-02-15"));
    String stranger = newUser().token();

    call(GET, portfolio + "/incomes", stranger, null).andExpect(status().isNotFound());
    call(GET, portfolio + "/incomes/summary", stranger, null).andExpect(status().isNotFound());
    call(DELETE, portfolio + "/incomes/" + id, stranger, null).andExpect(status().isNotFound());

    call(DELETE, portfolio + "/incomes/" + id, user.token(), null)
        .andExpect(status().isNoContent());
    call(GET, portfolio + "/incomes", user.token(), null)
        .andExpect(jsonPath("$.totalElements").value(0));
  }

  private ResultActions income(String type, String gross, String tax, String date)
      throws Exception {
    String body =
        """
        {"assetId":%d,"type":"%s","grossAmount":%s,"taxWithheld":%s,"paymentDate":"%s"}
        """
            .formatted(assetId, type, gross, tax, date);
    return call(POST, portfolio + "/incomes", user.token(), body);
  }
}
