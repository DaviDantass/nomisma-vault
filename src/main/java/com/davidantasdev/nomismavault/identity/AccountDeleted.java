package com.davidantasdev.nomismavault.identity;

import java.time.LocalDateTime;

/** Published inside the deletion transaction, so a listener failure rolls everything back. */
public record AccountDeleted(Long userId, LocalDateTime when) {}
