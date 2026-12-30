package com.davidantasdev.nomismavault.marketdata.internal;

import com.davidantasdev.nomismavault.marketdata.internal.EconomicIndicatorProvider.EconomicObservation;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class IndexValueRepository {

  private final JdbcTemplate jdbcTemplate;

  /** Overwrites existing days, because the provider may correct what it published. */
  public void save(String seriesCode, List<EconomicObservation> observations) {
    jdbcTemplate.batchUpdate(
        """
        insert into economic_index_values (series_code, reference_date, percent)
        values (?, ?, ?)
        on conflict (series_code, reference_date) do update set percent = excluded.percent
        """,
        observations.stream()
            .map(
                observation ->
                    new Object[] {seriesCode, observation.referenceDate(), observation.value()})
            .toList());
  }

  public Optional<LocalDate> findLastDate(String seriesCode) {
    return Optional.ofNullable(
        jdbcTemplate.queryForObject(
            "select max(reference_date) from economic_index_values where series_code = ?",
            LocalDate.class,
            seriesCode));
  }

  public Optional<LocalDate> findFirstDate(String seriesCode) {
    return Optional.ofNullable(
        jdbcTemplate.queryForObject(
            "select min(reference_date) from economic_index_values where series_code = ?",
            LocalDate.class,
            seriesCode));
  }

  /** Oldest first, including both dates. */
  public List<EconomicObservation> findBetween(String seriesCode, LocalDate from, LocalDate to) {
    return jdbcTemplate.query(
        """
        select percent, reference_date from economic_index_values
        where series_code = ? and reference_date between ? and ? order by reference_date
        """,
        (row, index) ->
            new EconomicObservation(
                row.getBigDecimal("percent"), row.getObject("reference_date", LocalDate.class)),
        seriesCode,
        from,
        to);
  }
}
