package com.davidantasdev.nomismavault.security;

import com.davidantasdev.nomismavault.entity.User;
import com.davidantasdev.nomismavault.entity.enums.Role;
import com.davidantasdev.nomismavault.repository.UserRepository;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Cria o primeiro administrador a partir do ambiente.
 *
 * <p>Uma conta existente nunca é promovida: qualquer pessoa pode ter se cadastrado antes com o
 * e-mail configurado, já que o cadastro não confirma a posse do e-mail.
 */
@Component
@Slf4j
public class AdminBootstrap implements ApplicationRunner {

  private static final int MIN_PASSWORD_LENGTH = 12;

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final String email;
  private final String password;

  public AdminBootstrap(
      UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      @Value("${admin.email:}") String email,
      @Value("${admin.password:}") String password) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.email = email.trim().toLowerCase(Locale.ROOT);
    this.password = password;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (email.isBlank()) {
      return;
    }
    var existing = userRepository.findByEmail(email);
    if (existing.isPresent()) {
      if (existing.get().getRole() != Role.ADMIN) {
        log.warn("ADMIN_EMAIL belongs to a regular account; no administrator was created");
      }
      return;
    }
    if (password.length() < MIN_PASSWORD_LENGTH) {
      throw new IllegalStateException(
          "ADMIN_PASSWORD deve ter ao menos " + MIN_PASSWORD_LENGTH + " caracteres");
    }
    User admin = new User();
    admin.setName("Administrator");
    admin.setEmail(email);
    admin.setPassword(passwordEncoder.encode(password));
    admin.setRole(Role.ADMIN);
    userRepository.save(admin);
    log.info("Administrator account created");
  }
}
