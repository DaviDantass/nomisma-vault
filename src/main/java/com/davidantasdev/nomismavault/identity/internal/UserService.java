package com.davidantasdev.nomismavault.identity.internal;

import com.davidantasdev.nomismavault.identity.AccountDeleted;
import com.davidantasdev.nomismavault.shared.BusinessException;
import com.davidantasdev.nomismavault.shared.ConflictException;
import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
  private final UserRepository userRepository;
  private final UserMapper userMapper;
  private final PasswordEncoder passwordEncoder;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  public UserResponse findById(Long id) {
    User user =
        userRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
    return userMapper.toResponse(user);
  }

  @Transactional
  public UserResponse createUser(UserRequest userRequest) {
    String email = userRequest.email().trim().toLowerCase(Locale.ROOT);
    if (userRepository.existsByEmail(email)) {
      throw new ConflictException("Email já cadastrado");
    }
    User user = userMapper.toEntity(userRequest);
    user.setEmail(email);
    user.setName(user.getName().trim());
    user.setPassword(encode(userRequest.password()));
    User savedUser = userRepository.save(user);
    return userMapper.toResponse(savedUser);
  }

  @Transactional
  public UserResponse updateProfile(Long id, ProfileUpdateRequest request) {
    User user = lockActive(id);

    String email = request.email().trim().toLowerCase(Locale.ROOT);
    boolean emailChanged = !user.getEmail().equals(email);
    boolean passwordChanged = request.newPassword() != null;

    if (emailChanged || passwordChanged) {
      requireCurrentPassword(user, request.currentPassword());
    }
    if (emailChanged && userRepository.existsByEmail(email)) {
      throw new ConflictException("Email já está em uso");
    }

    user.setName(request.name().trim());
    user.setEmail(email);
    if (passwordChanged) {
      user.setPassword(encode(request.newPassword()));
      user.invalidateSessions();
    }
    return userMapper.toResponse(user);
  }

  private void requireCurrentPassword(User user, String currentPassword) {
    if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPassword())) {
      throw new BusinessException("Senha atual incorreta");
    }
  }

  /** Keeps the financial history without identifying its owner. */
  @Transactional
  public void deleteAccount(Long id) {
    LocalDateTime now = LocalDateTime.now(clock);
    User user = lockActive(id);
    events.publishEvent(new AccountDeleted(id, now));
    userRepository.findById(user.getId()).orElseThrow().anonymize(now);
  }

  /** Concurrent edits would otherwise write stale columns back and undo a password change. */
  private User lockActive(Long id) {
    return userRepository
        .findByIdForUpdate(id)
        .filter(User::isEnabled)
        .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
  }

  /** BCrypt accepts at most 72 bytes, and accented characters take more than one. */
  private String encode(String password) {
    if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
      throw new BusinessException("Senha muito longa");
    }
    return passwordEncoder.encode(password);
  }
}
