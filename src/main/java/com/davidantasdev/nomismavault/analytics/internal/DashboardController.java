package com.davidantasdev.nomismavault.analytics.internal;

import com.davidantasdev.nomismavault.identity.AuthenticatedUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/dashboard")
@RequiredArgsConstructor
public class DashboardController {
  private final DashboardService dashboardService;
  private final AuthenticatedUserProvider authenticatedUserProvider;

  @GetMapping
  public ResponseEntity<DashboardResponse> get() {
    return ResponseEntity.ok(
        dashboardService.getForUser(authenticatedUserProvider.getCurrentUserId()));
  }
}
