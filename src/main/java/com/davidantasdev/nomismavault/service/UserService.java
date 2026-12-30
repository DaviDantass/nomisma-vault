package com.davidantasdev.nomismavault.service;

import com.davidantasdev.nomismavault.dto.request.ProfileUpdateRequest;
import com.davidantasdev.nomismavault.dto.request.UserRequest;
import com.davidantasdev.nomismavault.dto.response.UserResponse;
import com.davidantasdev.nomismavault.entity.User;
import com.davidantasdev.nomismavault.exception.BusinessException;
import com.davidantasdev.nomismavault.exception.ConflictException;
import com.davidantasdev.nomismavault.exception.ResourceNotFoundException;
import com.davidantasdev.nomismavault.mapper.UserMapper;
import com.davidantasdev.nomismavault.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
  private final UserRepository userRepository;
  private final UserMapper userMapper;
  private final PasswordEncoder passwordEncoder;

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
    User user =
        userRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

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
    }
    return userMapper.toResponse(user);
  }

  private void requireCurrentPassword(User user, String currentPassword) {
    if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPassword())) {
      throw new BusinessException("Senha atual incorreta");
    }
  }

  @Transactional
  public void delete(Long id) {
    User user =
        userRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
    userRepository.delete(user);
  }

  /** O BCrypt aceita até 72 bytes; caracteres acentuados ocupam mais de um. */
  private String encode(String password) {
    if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
      throw new BusinessException("Senha muito longa");
    }
    return passwordEncoder.encode(password);
  }
}
