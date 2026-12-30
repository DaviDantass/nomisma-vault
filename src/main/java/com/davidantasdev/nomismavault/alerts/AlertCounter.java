package com.davidantasdev.nomismavault.alerts;

/** Consulta de alertas para outros módulos. */
public interface AlertCounter {

  int countActive(Long userId);
}
