package com.davidantasdev.nomismavault.identity.internal;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** The subject is the user id because an e-mail can later belong to someone else. */
@Service
public class TokenService {

  private static final String ISSUER = "nomismaVaultApi";
  private static final String SESSION_VERSION = "sv";

  private final Algorithm algorithm;
  private final Duration expiration;
  private final Clock clock;

  public TokenService(
      @Value("${jwt.secret}") String secret,
      @Value("${jwt.expiration}") Duration expiration,
      Clock clock) {
    this.algorithm = Algorithm.HMAC256(secret);
    this.expiration = expiration;
    this.clock = clock;
  }

  public String generateToken(User user) {
    Instant now = clock.instant();
    return JWT.create()
        .withIssuer(ISSUER)
        .withSubject(user.getId().toString())
        .withClaim(SESSION_VERSION, user.getSessionVersion())
        .withIssuedAt(now)
        .withExpiresAt(now.plus(expiration))
        .sign(algorithm);
  }

  public Optional<AccessToken> read(String token) {
    try {
      DecodedJWT jwt = JWT.require(algorithm).withIssuer(ISSUER).build().verify(token);
      Integer sessionVersion = jwt.getClaim(SESSION_VERSION).asInt();
      return sessionVersion == null
          ? Optional.empty()
          : Optional.of(new AccessToken(Long.valueOf(jwt.getSubject()), sessionVersion));
    } catch (JWTVerificationException | NumberFormatException exception) {
      return Optional.empty();
    }
  }

  public record AccessToken(Long userId, int sessionVersion) {

    boolean isValidFor(User user) {
      return user.isEnabled() && user.getSessionVersion() == sessionVersion;
    }
  }
}
