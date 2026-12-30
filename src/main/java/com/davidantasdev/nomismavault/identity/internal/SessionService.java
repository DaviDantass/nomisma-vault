package com.davidantasdev.nomismavault.identity.internal;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Abre, renova e encerra sessões.
 *
 * <p>O refresh token tem a forma {@code idDaSessão.segredo} e vale uma única vez. Se um já trocado
 * reaparece, alguém o copiou: como não há como saber quem é o dono, a sessão inteira é encerrada.
 */
@Service
@Slf4j
public class SessionService {

  private static final int SECRET_BYTES = 32;

  private final SecureRandom random = new SecureRandom();
  private final UserSessionRepository sessions;
  private final TokenService tokenService;
  private final Duration lifetime;
  private final Clock clock;

  public SessionService(
      UserSessionRepository sessions,
      TokenService tokenService,
      @Value("${session.lifetime}") Duration lifetime,
      Clock clock) {
    this.sessions = sessions;
    this.tokenService = tokenService;
    this.lifetime = lifetime;
    this.clock = clock;
  }

  @Transactional
  public DataJWT open(User user) {
    LocalDateTime now = LocalDateTime.now(clock);
    sessions.deleteEndedSessionsOf(user.getId(), now);
    UUID id = UUID.randomUUID();
    String secret = newSecret();
    sessions.save(new UserSession(id, user, hash(secret), now, now.plus(lifetime)));
    return tokens(user, id, secret);
  }

  @Transactional(noRollbackFor = InsufficientAuthenticationException.class)
  public DataJWT refresh(String refreshToken) {
    LocalDateTime now = LocalDateTime.now(clock);
    Credential credential = Credential.parse(refreshToken).orElseThrow(SessionService::invalid);
    UserSession session =
        sessions
            .findForUpdate(credential.sessionId())
            .filter(found -> found.isActive(now))
            .orElseThrow(SessionService::invalid);

    if (!matches(session, credential)) {
      session.revoke(now);
      log.warn("Refresh token reused; session {} revoked", credential.sessionId());
      throw invalid();
    }
    String secret = newSecret();
    session.replaceToken(hash(secret));
    return tokens(session.getUser(), credential.sessionId(), secret);
  }

  /** Não informa se a sessão existia. */
  @Transactional
  public void close(String refreshToken) {
    Credential.parse(refreshToken)
        .flatMap(
            credential ->
                sessions
                    .findForUpdate(credential.sessionId())
                    .filter(session -> matches(session, credential)))
        .ifPresent(session -> session.revoke(LocalDateTime.now(clock)));
  }

  private DataJWT tokens(User user, UUID sessionId, String secret) {
    return new DataJWT(tokenService.generateToken(user), sessionId + "." + secret);
  }

  private String newSecret() {
    byte[] bytes = new byte[SECRET_BYTES];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private static boolean matches(UserSession session, Credential credential) {
    return MessageDigest.isEqual(
        session.getTokenHash().getBytes(StandardCharsets.US_ASCII),
        hash(credential.secret()).getBytes(StandardCharsets.US_ASCII));
  }

  /** SHA-256 basta porque o segredo é aleatório; BCrypt só é necessário para senhas humanas. */
  private static String hash(String secret) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException(exception);
    }
  }

  private static InsufficientAuthenticationException invalid() {
    return new InsufficientAuthenticationException("Invalid session");
  }

  private record Credential(UUID sessionId, String secret) {

    static Optional<Credential> parse(String token) {
      int separator = token.indexOf('.');
      if (separator < 0) {
        return Optional.empty();
      }
      try {
        return Optional.of(
            new Credential(
                UUID.fromString(token.substring(0, separator)), token.substring(separator + 1)));
      } catch (IllegalArgumentException exception) {
        return Optional.empty();
      }
    }
  }
}
