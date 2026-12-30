package com.davidantasdev.nomismavault;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class NomismaVaultApplicationTests extends PostgresIntegrationTest {

  @Autowired private Flyway flyway;
  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void startsOnPostgreSqlWithEveryMigrationApplied() {
    String version = jdbcTemplate.queryForObject("select version()", String.class);

    assertTrue(version.startsWith("PostgreSQL"), version);
    assertTrue(flyway.info().applied().length > 0);
    assertEquals(0, flyway.info().pending().length);
  }
}
