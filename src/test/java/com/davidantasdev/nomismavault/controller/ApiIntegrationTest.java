package com.davidantasdev.nomismavault.controller;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ApiIntegrationTest extends ApiTestSupport {

  @Test
  void healthEndpointIsPublicAndReportsServiceStatus() throws Exception {
    mockMvc
        .perform(get("/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"))
        .andExpect(jsonPath("$.service").value("NomismaVault"))
        .andExpect(jsonPath("$.timestamp").exists());
  }

  @Test
  void protectedEndpointRejectsAnonymousRequest() throws Exception {
    mockMvc.perform(get("/api/v1/me/portfolios")).andExpect(status().isUnauthorized());
  }

  @Test
  void registrationRejectsInvalidPayload() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                {"name":"","email":"invalid","password":""}
                                """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors").isArray())
        .andExpect(jsonPath("$.fieldErrors[*].field", hasItems("name", "email", "password")));
  }

  @Test
  void registrationCreatesUserAndDoesNotExposePassword() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                {"name":"API User","email":"api.user@example.com","password":"StrongPass123"}
                                """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNumber())
        .andExpect(jsonPath("$.name").value("API User"))
        .andExpect(jsonPath("$.email").value("api.user@example.com"))
        .andExpect(jsonPath("$.password").doesNotExist());
  }

  @Test
  void loginWithValidCredentialsReturnsJwt() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                {"name":"Login User","email":"login.user@example.com","password":"StrongPass123"}
                                """))
        .andExpect(status().isCreated());

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                {"email":"login.user@example.com","password":"StrongPass123"}
                                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").isNotEmpty());
  }
}
