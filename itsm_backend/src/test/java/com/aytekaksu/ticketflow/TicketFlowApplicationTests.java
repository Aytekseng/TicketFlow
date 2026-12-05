package com.aytekaksu.ticketflow;

import com.aytekaksu.ticketflow.support.PostgresTestcontainer;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the whole application against a real PostgreSQL. Hibernate runs with ddl-auto=validate,
 * so this also proves that the Flyway migrations and the JPA entities match.
 */
@SpringBootTest(properties = {
        "spring.app.upload.dir=${java.io.tmpdir}/ticketflow-test-uploads",
        // no Kafka broker in this test: do not try to create topics on startup
        "spring.kafka.admin.auto-create=false",
        // no OpenTelemetry collector either: do not export traces or metrics
        "management.tracing.export.enabled=false",
        "management.otlp.metrics.export.enabled=false"
})
@Import(PostgresTestcontainer.class)
class TicketFlowApplicationTests {

    @Autowired
    private Flyway flyway;

    @Test
    void contextLoads_andAllMigrationsAreApplied() {
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("6");
    }
}
