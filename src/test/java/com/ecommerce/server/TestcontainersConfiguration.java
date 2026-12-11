package com.ecommerce.server;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Starts a disposable PostgreSQL container for tests run on the host.
 *
 * <p>When the tests run inside Docker Compose (see {@code compose.yaml}), a
 * dedicated PostgreSQL service is already available. Setting
 * {@code TESTCONTAINERS_ENABLED=false} disables this container and lets the
 * datasource settings from the environment take over.
 */
@TestConfiguration(proxyBeanMethods = false)
@ConditionalOnProperty(
        name = "testcontainers.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer("postgres:17-alpine");
    }
}
