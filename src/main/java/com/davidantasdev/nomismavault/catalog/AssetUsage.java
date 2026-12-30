package com.davidantasdev.nomismavault.catalog;

/** Implemented by modules that reference assets, so the catalog does not depend on them. */
public interface AssetUsage {

  boolean usesAsset(Long assetId);
}
