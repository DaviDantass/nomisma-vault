package com.davidantasdev.nomismavault.catalog;

/**
 * Published inside the transaction that registers or removes a split.
 *
 * @param adjustment what to apply to values from before the effective date
 */
public record SplitsChanged(Long assetId, Split adjustment) {}
