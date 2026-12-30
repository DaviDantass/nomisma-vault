package com.davidantasdev.nomismavault.catalog;

/**
 * Implementada pelos módulos que referenciam ativos.
 *
 * <p>Assim o catálogo descobre se pode excluir um ativo sem conhecer carteiras ou alertas.
 */
public interface AssetUsage {

  boolean usesAsset(Long assetId);
}
