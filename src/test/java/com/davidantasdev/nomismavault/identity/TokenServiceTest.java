package com.davidantasdev.nomismavault.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.davidantasdev.nomismavault.identity.internal.TokenService;
import com.davidantasdev.nomismavault.identity.internal.User;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TokenServiceTest {

  private static final String SECRET = "test-secret";

  @ParameterizedTest
  @ValueSource(strings = {"UTC", "America/Sao_Paulo"})
  void lifetimeIsTheConfiguredDurationInAnyTimeZone(String zone) {
    Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    TokenService service = service(Clock.fixed(now, ZoneId.of(zone)));

    Instant expiresAt = JWT.decode(service.generateToken(user())).getExpiresAtAsInstant();

    assertEquals(now.plus(Duration.ofMinutes(30)), expiresAt);
  }

  @Test
  void acceptsOnlyValidTokensThatIdentifyAUserById() {
    TokenService service = service(Clock.systemUTC());
    String legacy =
        JWT.create()
            .withIssuer("nomismaVaultApi")
            .withSubject("alice@example.com")
            .sign(Algorithm.HMAC256(SECRET));
    String expired =
        service(Clock.fixed(Instant.now().minus(Duration.ofHours(1)), ZoneId.of("UTC")))
            .generateToken(user());

    assertEquals(42L, service.findUserId(service.generateToken(user())).orElseThrow());
    assertTrue(service.findUserId(legacy).isEmpty());
    assertTrue(service.findUserId(expired).isEmpty());
    assertTrue(service.findUserId("garbage").isEmpty());
  }

  private static TokenService service(Clock clock) {
    return new TokenService(SECRET, Duration.ofMinutes(30), clock);
  }

  private static User user() {
    User user = new User();
    user.setId(42L);
    return user;
  }
}
