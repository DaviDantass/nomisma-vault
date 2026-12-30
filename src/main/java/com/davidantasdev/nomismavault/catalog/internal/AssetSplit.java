package com.davidantasdev.nomismavault.catalog.internal;

import com.davidantasdev.nomismavault.catalog.Asset;
import com.davidantasdev.nomismavault.catalog.Split;
import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "asset_splits")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AssetSplit {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "asset_id", nullable = false)
  private Asset asset;

  @Column(name = "effective_date", nullable = false)
  private LocalDate effectiveDate;

  @Column(name = "old_shares", nullable = false)
  private int oldShares;

  @Column(name = "new_shares", nullable = false)
  private int newShares;

  AssetSplit(Asset asset, Split split) {
    this.asset = asset;
    this.effectiveDate = split.effectiveDate();
    this.oldShares = split.oldShares();
    this.newShares = split.newShares();
  }

  public Split toSplit() {
    return new Split(effectiveDate, oldShares, newShares);
  }
}
