package com.davidantasdev.nomismavault.identity;

import com.davidantasdev.nomismavault.identity.internal.User;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AuthenticatedUserProvider {

  public Long getCurrentUserId() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null || !(authentication.getPrincipal() instanceof User user)) {
      throw new AuthenticationCredentialsNotFoundException("Autenticação necessária");
    }
    return user.getId();
  }
}
