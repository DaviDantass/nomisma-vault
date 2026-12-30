package com.davidantasdev.nomismavault;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/** Quebra o build se um módulo usar o interior de outro, criar ciclo ou dependência não listada. */
class ModularityTest {

  @Test
  void modulesRespectTheirBoundaries() {
    ApplicationModules.of(NomismaVaultApplication.class).verify();
  }
}
