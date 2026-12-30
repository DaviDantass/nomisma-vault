package com.davidantasdev.nomismavault.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.davidantasdev.nomismavault.ApiTestSupport;
import com.davidantasdev.nomismavault.identity.internal.AdminBootstrap;
import com.davidantasdev.nomismavault.identity.internal.Role;
import org.junit.jupiter.api.Test;

class IdentitySecurityTest extends ApiTestSupport {

  @Test
  void oldTokenNeverOpensTheAccountThatReusedTheEmail() throws Exception {
    TestUser alice = newUser();
    call(PUT, "/me", alice.token(), profile(unique("new.") + "@example.com", null, PASSWORD))
        .andExpect(status().isOk());
    call(POST, "/auth/register", null, registration(alice.email(), PASSWORD))
        .andExpect(status().isCreated());

    call(GET, "/me", alice.token(), null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(alice.id()));
  }

  @Test
  void changingEmailOrPasswordRequiresTheCurrentPassword() throws Exception {
    TestUser user = newUser();
    String newEmail = unique("other.") + "@example.com";

    call(PUT, "/me", user.token(), profile(newEmail, null, null))
        .andExpect(status().isBadRequest());
    call(PUT, "/me", user.token(), profile(user.email(), "AnotherPass1", "wrong"))
        .andExpect(status().isBadRequest());
    call(PUT, "/me", user.token(), profile(user.email(), null, null)).andExpect(status().isOk());
    call(PUT, "/me", user.token(), profile(user.email(), "AnotherPass1", PASSWORD))
        .andExpect(status().isOk());

    call(POST, "/auth/login", null, login(user.email(), "AnotherPass1")).andExpect(status().isOk());
  }

  @Test
  void missingInvalidOrWrongCredentialsReturn401() throws Exception {
    TestUser user = newUser();

    call(GET, "/me", null, null).andExpect(status().isUnauthorized());
    call(GET, "/me", "not-a-token", null).andExpect(status().isUnauthorized());
    call(POST, "/auth/login", null, login(user.email(), "wrong-password"))
        .andExpect(status().isUnauthorized());
    call(POST, "/auth/login", null, login("nobody@example.com", "wrong-password"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void aStaleTokenDoesNotBlockLogin() throws Exception {
    TestUser user = newUser();
    call(POST, "/auth/login", "stale-token", login(user.email(), PASSWORD))
        .andExpect(status().isOk());
  }

  @Test
  void registrationRejectsShortPasswords() throws Exception {
    call(POST, "/auth/register", null, registration(unique("s.") + "@example.com", "12345"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void bootstrapCreatesAnAdminButNeverPromotesAnExistingAccount() {
    String adminEmail = unique("admin.") + "@example.com";
    bootstrap(adminEmail, "a-long-password").run(null);
    assertEquals(Role.ADMIN, userRepository.findByEmail(adminEmail).orElseThrow().getRole());

    TestUser regular = newUser();
    bootstrap(regular.email(), "a-long-password").run(null);
    assertEquals(Role.USER, userRepository.findById(regular.id()).orElseThrow().getRole());
    assertTrue(
        passwordEncoder.matches(
            PASSWORD, userRepository.findById(regular.id()).orElseThrow().getPassword()));

    String weak = unique("weak.") + "@example.com";
    assertThrows(IllegalStateException.class, () -> bootstrap(weak, "short").run(null));
    assertFalse(userRepository.existsByEmail(weak));
  }

  private AdminBootstrap bootstrap(String email, String password) {
    return new AdminBootstrap(userRepository, passwordEncoder, email, password);
  }

  private static String login(String email, String password) {
    return "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
  }

  private static String registration(String email, String password) {
    return "{\"name\":\"Someone\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
  }

  private static String profile(String email, String newPassword, String currentPassword) {
    return "{\"name\":\"Someone\",\"email\":\"%s\",\"newPassword\":%s,\"currentPassword\":%s}"
        .formatted(email, quoted(newPassword), quoted(currentPassword));
  }

  private static String quoted(String value) {
    return value == null ? "null" : "\"" + value + "\"";
  }
}
