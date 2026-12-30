package com.davidantasdev.nomismavault.shared;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Business dates follow the B3 time zone, not the server's. */
@Configuration
public class ClockConfig {

  public static final String BUSINESS_ZONE = "America/Sao_Paulo";

  @Bean
  public Clock clock() {
    return Clock.system(ZoneId.of(BUSINESS_ZONE));
  }
}
