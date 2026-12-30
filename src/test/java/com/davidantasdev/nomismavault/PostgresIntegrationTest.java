package com.davidantasdev.nomismavault;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Base for tests that need the application context.
 *
 * <p>One PostgreSQL container is shared by the whole run and removed by Testcontainers when the JVM
 * exits. Data is shared too, so each test must create its own uniquely named records.
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class PostgresIntegrationTest {

  @ServiceConnection
  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:15-alpine");

  static {
    POSTGRES.start();
  }
}
