package com.davidantasdev.nomismavault.catalog;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "assets")
/**
 * Instrumento financeiro conhecido pelo sistema.
 *
 * <p>O preço não é um atributo estrutural do ativo: {@code currentPrice} guarda somente a última
 * cotação conhecida pelo NomismaVault, com a data em {@code lastUpdate}.
 */
public class Asset {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "ticker", length = 20, nullable = false, unique = true)
  @NotBlank(message = "Ticker não pode ser vazio")
  private String ticker;

  @Column(name = "name", length = 200, nullable = false)
  @NotBlank(message = "Nome do ativo não pode ser vazio")
  private String name;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "category_id", nullable = false)
  @NotNull(message = "Categoria não pode ser nula")
  private InvestmentCategory category;

  /** Última cotação conhecida, que pode estar desatualizada quando o provedor falhar. */
  @Column(name = "current_price", precision = 20, scale = 8)
  @DecimalMin(value = "0", message = "Preço não pode ser negativo")
  private BigDecimal currentPrice;

  /** Momento em que {@link #currentPrice} foi observado ou informado pela última vez. */
  @Column(name = "last_update")
  private LocalDateTime lastUpdate;

  /** Última tentativa de cotação, com ou sem sucesso; define a vez de cada ativo na fila. */
  @Column(name = "last_quote_attempt_at")
  private LocalDateTime lastQuoteAttemptAt;

  @Column(name = "created_at", updatable = false)
  @CreationTimestamp
  private LocalDateTime createdAt;

  /** Ativos em uso são desativados em vez de excluídos: aceitam venda, mas não nova compra. */
  @Column(name = "active", nullable = false)
  private boolean active = true;

  public Asset() {}

  public Asset(String ticker, String name, InvestmentCategory category) {
    this.ticker = ticker;
    this.name = name;
    this.category = category;
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getTicker() {
    return ticker;
  }

  public void setTicker(String ticker) {
    this.ticker = ticker;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public InvestmentCategory getCategory() {
    return category;
  }

  public void setCategory(InvestmentCategory category) {
    this.category = category;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }

  public BigDecimal getCurrentPrice() {
    return currentPrice;
  }

  public void setCurrentPrice(BigDecimal currentPrice) {
    this.currentPrice = currentPrice;
  }

  /** Atualiza atomicamente a última cotação conhecida e quando ela foi observada. */
  public void updateLastKnownPrice(BigDecimal price, LocalDateTime observedAt) {
    this.currentPrice = price;
    this.lastUpdate = observedAt;
  }

  public LocalDateTime getLastQuoteAttemptAt() {
    return lastQuoteAttemptAt;
  }

  public void setLastQuoteAttemptAt(LocalDateTime lastQuoteAttemptAt) {
    this.lastQuoteAttemptAt = lastQuoteAttemptAt;
  }

  public LocalDateTime getLastUpdate() {
    return lastUpdate;
  }

  public void setLastUpdate(LocalDateTime lastUpdate) {
    this.lastUpdate = lastUpdate;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }

  @Override
  public String toString() {
    return "Asset{"
        + "id="
        + id
        + ", ticker='"
        + ticker
        + '\''
        + ", name='"
        + name
        + '\''
        + ", currentPrice="
        + currentPrice
        + ", createdAt="
        + createdAt
        + '}';
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (o == null || getClass() != o.getClass()) return false;
    Asset asset = (Asset) o;
    return Objects.equals(id, asset.id) && Objects.equals(ticker, asset.ticker);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, ticker);
  }
}
