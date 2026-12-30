/** Visões consolidadas: dashboard e evolução do patrimônio. */
@ApplicationModule(
    allowedDependencies = {"shared", "identity", "marketdata", "portfolio", "alerts"})
package com.davidantasdev.nomismavault.analytics;

import org.springframework.modulith.ApplicationModule;
