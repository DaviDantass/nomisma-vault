package com.davidantasdev.nomismavault.service;

import com.davidantasdev.nomismavault.dto.request.ProfileUpdateRequest;
import com.davidantasdev.nomismavault.dto.request.UserRequest;
import com.davidantasdev.nomismavault.dto.response.UserResponse;
import com.davidantasdev.nomismavault.entity.User;
import com.davidantasdev.nomismavault.exception.BusinessException;
import com.davidantasdev.nomismavault.exception.ResourceNotFoundException;
import com.davidantasdev.nomismavault.mapper.UserMapper;
import com.davidantasdev.nomismavault.repository.UserRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
            .orElseThrow(
                () -> new ResourceNotFoundException("Usuário não encontrado com ID: " + id));
    return userMapper.toResponse(user);
  }

  public UserResponse findByEmail(String email) {
    User user =
        userRepository
            .findByEmail(email)
            .orElseThrow(
                () -> new ResourceNotFoundException("Usuario nao encontrado com email: " + email));
    return userMapper.toResponse(user);
  }

  public Page<UserResponse> findAll(Pageable pageable) {
    return userRepository.findAll(pageable).map(userMapper::toResponse);
  }

  @Transactional
  public UserResponse createUser(UserRequest userRequest) {
    if (userRequest == null) {
      throw new IllegalArgumentException("UserRequest não pode ser null");
    }
    String email = userRequest.email().trim().toLowerCase(Locale.ROOT);
    if (userRepository.existsByEmail(email)) {
      throw new BusinessException("Email já cadastrado: " + email);
    }
    User user = userMapper.toEntity(userRequest);
    user.setEmail(email);
    user.setName(user.getName().trim());
    user.setPassword(passwordEncoder.encode(userRequest.password()));
    User savedUser = userRepository.save(user);
    return userMapper.toResponse(savedUser);
  }

  @Transactional
  public UserResponse updateProfile(Long id, ProfileUpdateRequest request) {
    User user =
        userRepository
            .findById(id)
            .orElseThrow(
                () -> new ResourceNotFoundException("Usuario nao encontrado com ID: " + id));

    String email = request.email().trim().toLowerCase(Locale.ROOT);
    boolean emailChanged = !user.getEmail().equals(email);
    boolean passwordChanged = request.newPassword() != null;

    if (emailChanged || passwordChanged) {
      requireCurrentPassword(user, request.currentPassword());
    }
    if (emailChanged && userRepository.existsByEmail(email)) {
      throw new BusinessException("Email já está em uso");
    }

    user.setName(request.name().trim());
    user.setEmail(email);
    if (passwordChanged) {
      user.setPassword(passwordEncoder.encode(request.newPassword()));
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
            .orElseThrow(
                () -> new ResourceNotFoundException("Usuario nao encontrado com ID: " + id));
    userRepository.delete(user);
  }
}
