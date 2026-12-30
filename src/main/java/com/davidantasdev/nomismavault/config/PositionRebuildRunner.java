package com.davidantasdev.nomismavault.config;

import com.davidantasdev.nomismavault.repository.PortfolioRepository;
import com.davidantasdev.nomismavault.service.PositionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Corrige, sob demanda, posições gravadas pela regra antiga. Pode rodar mais de uma vez. */
@Component
@ConditionalOnProperty("positions.rebuild-on-startup")
@RequiredArgsConstructor
@Slf4j
public class PositionRebuildRunner implements ApplicationRunner {

  private final PortfolioRepository portfolioRepository;
  private final PositionService positionService;

  @Override
  public void run(ApplicationArguments args) {
    var portfolioIds = portfolioRepository.findAllIds();
    int invalid = portfolioIds.stream().mapToInt(positionService::rebuild).sum();
    log.info("Rebuilt {} portfolios; {} invalid histories", portfolioIds.size(), invalid);
  }
}
