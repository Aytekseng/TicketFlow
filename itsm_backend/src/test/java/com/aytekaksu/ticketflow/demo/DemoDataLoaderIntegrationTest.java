package com.aytekaksu.ticketflow.demo;

import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.repository.CommentRepository;
import com.aytekaksu.ticketflow.repository.ProductRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.repository.WorklogRepository;
import com.aytekaksu.ticketflow.support.PostgresTestcontainer;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the context with the "demo" profile on an empty PostgreSQL (Flyway schema), the same
 * way the application starts: the loader runs once on startup.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("demo")
@Import({PostgresTestcontainer.class, DemoDataLoader.class, DemoDataLoaderIntegrationTest.Jdbc.class})
class DemoDataLoaderIntegrationTest {

    @TestConfiguration
    static class Jdbc {
        @Bean JdbcTemplate jdbcTemplate(DataSource dataSource) { return new JdbcTemplate(dataSource); }
    }

    @Autowired DemoDataLoader loader;
    @Autowired UserRepository userRepository;
    @Autowired ProductRepository productRepository;
    @Autowired TicketRepository ticketRepository;
    @Autowired CommentRepository commentRepository;
    @Autowired WorklogRepository worklogRepository;
    @Autowired EntityManager entityManager;

    @Test void emptyDatabase_getsDemoAccountsProductsAndTickets() {
        entityManager.clear();

        assertThat(userRepository.findAll()).extracting(User::getKeycloakId).containsExactlyInAnyOrder(
                DemoDataLoader.CUSTOMER_ID, DemoDataLoader.AGENT_ID, DemoDataLoader.MANAGER_ID, DemoDataLoader.ADMIN_ID);
        assertThat(productRepository.count()).isEqualTo(3);
        assertThat(commentRepository.count()).isEqualTo(4);
        assertThat(worklogRepository.count()).isEqualTo(5);

        List<Ticket> tickets = ticketRepository.findAll();
        assertThat(tickets).hasSize(7);
        // one of each status, so every screen and report has something to show
        assertThat(tickets).extracting(Ticket::getStatus).containsAll(Set.of(Status.values()));
        // creation times are moved into the past and SLA targets follow the rule hours
        assertThat(tickets).allSatisfy(t -> assertThat(t.getCreatedAt()).isBefore(LocalDateTime.now().minusMinutes(30)));
        // exactly one open ticket is past its SLA (shown as breached, triggers the breach e-mail)
        assertThat(tickets).filteredOn(t -> t.getStatus() == Status.IN_PROGRESS && t.getSlaTargetDate().isBefore(LocalDateTime.now()))
                .hasSize(1);
    }

    @Test void runningAgain_addsNothing() {
        long users = userRepository.count(), tickets = ticketRepository.count(), products = productRepository.count();

        loader.run(null);

        assertThat(userRepository.count()).isEqualTo(users);
        assertThat(ticketRepository.count()).isEqualTo(tickets);
        assertThat(productRepository.count()).isEqualTo(products);
    }
}
