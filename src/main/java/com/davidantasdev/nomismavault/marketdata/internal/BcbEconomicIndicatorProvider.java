package com.davidantasdev.nomismavault.marketdata.internal;

import com.davidantasdev.nomismavault.shared.MarketDataNotFoundException;
import com.davidantasdev.nomismavault.shared.MarketDataUnavailableException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@Component
public class BcbEconomicIndicatorProvider implements EconomicIndicatorProvider {

  private static final DateTimeFormatter BCB_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private final RestTemplate restTemplate;
  private final String baseUrl;
  private final ProviderGuard guard;

  public BcbEconomicIndicatorProvider(
      RestTemplate restTemplate,
      @Value("${bcb.api.url:https://api.bcb.gov.br/dados/serie/bcdata.sgs}") String baseUrl,
      ProviderGuard guard) {
    this.restTemplate = restTemplate;
    this.baseUrl = baseUrl;
    this.guard = guard;
  }

  @Override
  public EconomicObservation getLatest(String seriesCode) {
    return guard.call("bcb", () -> fetchLatest(seriesCode));
  }

  @Override
  public List<EconomicObservation> getBetween(String seriesCode, LocalDate from, LocalDate to) {
    String query =
        "?formato=json&dataInicial=%s&dataFinal=%s"
            .formatted(BCB_DATE.format(from), BCB_DATE.format(to));
    return guard.call("bcb", () -> fetch(seriesCode, query));
  }

  private EconomicObservation fetchLatest(String seriesCode) {
    return fetch(seriesCode, "/ultimos/1?formato=json").stream()
        .findFirst()
        .orElseThrow(() -> new MarketDataNotFoundException("Indicador econômico sem observações"));
  }

  private List<EconomicObservation> fetch(String seriesCode, String query) {
    try {
      BcbEntry[] entries =
          restTemplate.getForObject(
              baseUrl + "." + seriesCode + "/dados" + query, BcbEntry[].class);
      return Arrays.stream(entries == null ? new BcbEntry[0] : entries)
          .map(
              entry ->
                  new EconomicObservation(
                      new BigDecimal(entry.value().replace(',', '.')),
                      LocalDate.parse(entry.date(), BCB_DATE)))
          .toList();
    } catch (HttpClientErrorException.NotFound exception) {
      return List.of();
    } catch (Exception exception) {
      throw new MarketDataUnavailableException("Indicador econômico indisponível", exception);
    }
  }

  private record BcbEntry(String data, String valor) {
    String date() {
      return data;
    }

    String value() {
      return valor;
    }
  }
}
