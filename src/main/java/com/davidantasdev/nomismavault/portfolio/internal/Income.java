package com.davidantasdev.nomismavault.portfolio.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "incomes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Income {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "portfolio_id", nullable = false)
  private Portfolio portfolio;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "asset_id", nullable = false)
  private Asset asset;

  @Enumerated(EnumType.STRING)
  @Column(name = "type", nullable = false, length = 20)
  private IncomeType type;

  @Column(name = "gross_amount", nullable = false, precision = 20, scale = 2)
  private BigDecimal grossAmount;

  @Column(name = "tax_withheld", nullable = false, precision = 20, scale = 2)
  private BigDecimal taxWithheld;

  @Column(name = "payment_date", nullable = false)
  private LocalDate paymentDate;

  Income(Portfolio portfolio, Asset asset, IncomeRequest request) {
    this.portfolio = portfolio;
    this.asset = asset;
    this.type = request.type();
    this.grossAmount = request.grossAmount();
    this.taxWithheld = request.taxWithheld() == null ? BigDecimal.ZERO : request.taxWithheld();
    this.paymentDate = request.paymentDate();
  }

  public BigDecimal getNetAmount() {
    return grossAmount.subtract(taxWithheld);
  }
}
