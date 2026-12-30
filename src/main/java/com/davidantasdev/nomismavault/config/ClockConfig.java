package com.davidantasdev.nomismavault.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Relógio único da aplicação: datas de negócio seguem o fuso da B3, não o do servidor. */
@Configuration
public class ClockConfig {

  public static final String BUSINESS_ZONE = "America/Sao_Paulo";

  @Bean
  public Clock clock() {
    return Clock.system(ZoneId.of(BUSINESS_ZONE));
  }
}
