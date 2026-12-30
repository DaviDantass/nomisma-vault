package com.davidantasdev.nomismavault.identity.internal;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select session from UserSession session where session.id = :id")
  Optional<UserSession> findForUpdate(UUID id);

  @Modifying
  @Query(
      """
      delete from UserSession session
      where session.user.id = :userId and (session.expiresAt < :now or session.revokedAt is not null)
      """)
  void deleteEndedSessionsOf(Long userId, LocalDateTime now);
}
