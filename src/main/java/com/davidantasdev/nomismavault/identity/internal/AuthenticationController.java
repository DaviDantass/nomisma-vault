package com.davidantasdev.nomismavault.identity.internal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthenticationController {

  private final AuthenticationManager authenticationManager;
  private final SessionService sessionService;
  private final LoginLimiter loginLimiter;
  private final UserService userService;

  public AuthenticationController(
      AuthenticationManager authenticationManager,
      SessionService sessionService,
      LoginLimiter loginLimiter,
      UserService userService) {
    this.authenticationManager = authenticationManager;
    this.sessionService = sessionService;
    this.loginLimiter = loginLimiter;
    this.userService = userService;
  }

  @PostMapping("/login")
  public ResponseEntity<DataJWT> login(
      @RequestBody @Valid AuthenticationRequest request, HttpServletRequest http) {
    String address = http.getRemoteAddr();
    loginLimiter.register(request.email(), address);
    var authentication =
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email(), request.password()));
    loginLimiter.succeeded(request.email(), address);
    return ResponseEntity.ok(sessionService.open((User) authentication.getPrincipal()));
  }

  @PostMapping("/refresh")
  public DataJWT refresh(@RequestBody @Valid RefreshRequest request) {
    return sessionService.refresh(request.refreshToken());
  }

  @PostMapping("/logout")
  public ResponseEntity<Void> logout(@RequestBody @Valid RefreshRequest request) {
    sessionService.close(request.refreshToken());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/register")
  public ResponseEntity<UserResponse> register(@RequestBody @Valid UserRequest request) {
    UserResponse user = userService.createUser(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(user);
  }
}
