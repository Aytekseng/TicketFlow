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
@SpringBootTest(properties = "spring.app.upload.dir=${java.io.tmpdir}/ticketflow-test-uploads")
@Import(PostgresTestcontainer.class)
class TicketFlowApplicationTests {

    @Autowired
    private Flyway flyway;

    @Test
    void contextLoads_andAllMigrationsAreApplied() {
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("5");
    }
}
