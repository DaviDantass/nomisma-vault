package com.davidantasdev.nomismavault.catalog.internal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetSplitRepository extends JpaRepository<AssetSplit, Long> {

  List<AssetSplit> findAllByAssetIdInOrderByEffectiveDate(Collection<Long> assetIds);

  Optional<AssetSplit> findByIdAndAssetId(Long id, Long assetId);
}
