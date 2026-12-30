package com.davidantasdev.nomismavault.marketdata.internal;

import com.davidantasdev.nomismavault.shared.ResourceNotFoundException;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EconomicIndicatorService {

  private static final Map<String, IndicatorDefinition> INDICATORS =
      Map.of(
          "selic", new IndicatorDefinition(Series.SELIC_DAILY, "SELIC diária"),
          "cdi", new IndicatorDefinition(Series.CDI_DAILY, "CDI diário"),
          "ipca", new IndicatorDefinition(Series.IPCA_MONTHLY, "IPCA mensal"));

  private final EconomicIndicatorProvider provider;

  @Cacheable(
      value = "economic-indicators",
      key = "#indicator.toLowerCase(T(java.util.Locale).ROOT)")
  public EconomicIndicatorResponse getLatest(String indicator) {
    String normalized = indicator.toLowerCase(Locale.ROOT);
    IndicatorDefinition definition = INDICATORS.get(normalized);
    if (definition == null) {
      throw new ResourceNotFoundException("Indicador não suportado: " + indicator);
    }
    var observation = provider.getLatest(definition.seriesCode());
    return new EconomicIndicatorResponse(
        normalized,
        definition.seriesCode(),
        definition.name(),
        observation.value(),
        observation.referenceDate());
  }

  private record IndicatorDefinition(String seriesCode, String name) {}
}
