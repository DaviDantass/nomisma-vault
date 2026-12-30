package com.davidantasdev.nomismavault.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.Objects;
import org.hibernate.annotations.CreationTimestamp;

@Entity
/** Excluir uma carteira apenas a arquiva: transações e posições continuam no banco. */
@Table(name = "portfolios")
public class Portfolio {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  @NotNull(message = "Usuário não pode ser nulo")
  private User user;

  @Column(name = "name", length = 100, nullable = false)
  @NotBlank(message = "Nome da carteira não pode ser vazio")
  private String name;

  @Column(name = "description", columnDefinition = "TEXT")
  private String description;

  @Column(name = "created_at", updatable = false)
  @CreationTimestamp
  private LocalDateTime createdAt;

  @Column(name = "archived_at")
  private LocalDateTime archivedAt;

  public Portfolio() {}

  public Portfolio(User user, String name, String description) {
    this.user = user;
    this.name = name;
    this.description = description;
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public User getUser() {
    return user;
  }

  public void setUser(User user) {
    this.user = user;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public void archive(LocalDateTime when) {
    this.archivedAt = when;
  }

  public LocalDateTime getArchivedAt() {
    return archivedAt;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }

  @Override
  public String toString() {
    return "Portfolio{" + "id=" + id + ", name='" + name + '\'' + ", createdAt=" + createdAt + '}';
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (o == null || getClass() != o.getClass()) return false;
    Portfolio portfolio = (Portfolio) o;
    return Objects.equals(id, portfolio.id)
        && Objects.equals(user, portfolio.user)
        && Objects.equals(name, portfolio.name);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, user, name);
  }
}
