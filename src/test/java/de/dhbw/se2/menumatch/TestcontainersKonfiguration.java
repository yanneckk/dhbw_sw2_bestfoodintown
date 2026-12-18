package de.dhbw.se2.menumatch;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Starts a real PostgreSQL/PostGIS instance in Docker for the tests.
 * Flyway applies the schema and the demo data of the pilot region on startup.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersKonfiguration {

    static final String POSTGIS_IMAGE = System.getProperty("postgis.image", "postgis/postgis:16-3.4");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgis() {
        return new PostgreSQLContainer(DockerImageName.parse(POSTGIS_IMAGE).asCompatibleSubstituteFor("postgres"))
                .withDatabaseName("menumatch");
    }
}
