package com.davidantasdev.nomismavault.identity.internal;

import java.time.LocalDateTime;

public record UserResponse(
    Long id, String name, String email, LocalDateTime createdAt, LocalDateTime updatedAt) {}
