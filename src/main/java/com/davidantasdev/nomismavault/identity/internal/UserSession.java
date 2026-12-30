package com.davidantasdev.nomismavault.identity.internal;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

/** Um login. Guarda só o hash do refresh token em uso no momento. */
@Entity
@Table(name = "user_sessions")
public class UserSession {

  @Id private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Column(name = "token_hash", nullable = false, length = 64)
  private String tokenHash;

  @Column(name = "session_version", nullable = false)
  private int sessionVersion;

  @Column(name = "expires_at", nullable = false)
  private LocalDateTime expiresAt;

  @Column(name = "revoked_at")
  private LocalDateTime revokedAt;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  protected UserSession() {}

  UserSession(UUID id, User user, String tokenHash, LocalDateTime now, LocalDateTime expiresAt) {
    this.id = id;
    this.user = user;
    this.tokenHash = tokenHash;
    this.sessionVersion = user.getSessionVersion();
    this.createdAt = now;
    this.expiresAt = expiresAt;
  }

  boolean isActive(LocalDateTime now) {
    return revokedAt == null
        && now.isBefore(expiresAt)
        && user.isEnabled()
        && user.getSessionVersion() == sessionVersion;
  }

  void replaceToken(String newTokenHash) {
    this.tokenHash = newTokenHash;
  }

  void revoke(LocalDateTime now) {
    if (revokedAt == null) {
      revokedAt = now;
    }
  }

  User getUser() {
    return user;
  }

  String getTokenHash() {
    return tokenHash;
  }
}
