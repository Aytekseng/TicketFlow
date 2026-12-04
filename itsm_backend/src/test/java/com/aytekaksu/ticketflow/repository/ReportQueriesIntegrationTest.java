package com.aytekaksu.ticketflow.repository;

import com.aytekaksu.ticketflow.dto.response.ReportSummaryResponse;
import com.aytekaksu.ticketflow.dto.response.ReportSummaryResponse.AgentStats;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.Ticket.Priority;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.entity.Worklog;
import com.aytekaksu.ticketflow.service.impl.ReportServiceImpl;
import com.aytekaksu.ticketflow.support.PostgresTestcontainer;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Runs the report queries (JPQL projections) and ReportServiceImpl against a real PostgreSQL
 * with the Flyway schema. Unit tests with mocks cannot catch mistakes in these queries.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PostgresTestcontainer.class, ReportServiceImpl.class})
class ReportQueriesIntegrationTest {

    @Autowired private UserRepository userRepository;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private WorklogRepository worklogRepository;
    @Autowired private ReportServiceImpl reportService;
    @Autowired private EntityManager entityManager;

    private final LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    private User busyAgent;
    private User freeAgent;

    @BeforeEach
    void seed() {
        User customer = userRepository.save(user("customer", "Cem Customer", User.Role.ITSM_USER, true));
        freeAgent = userRepository.save(user("agent-a", "Ayşe Agent", User.Role.ITSM_AGENT, true));
        busyAgent = userRepository.save(user("agent-b", "Bora Agent", User.Role.ITSM_AGENT, false));

        // open, unassigned, SLA already passed
        ticket(customer, null, Status.NEW, Priority.HIGH, now.minusHours(5), now.minusHours(1), null);
        // open, SLA in the future
        ticket(customer, freeAgent, Status.IN_PROGRESS, Priority.MEDIUM, now.minusHours(1), now.plusHours(23), null);
        // resolved in 2h, before its SLA
        Ticket closed = ticket(customer, freeAgent, Status.CLOSED, Priority.LOW,
                now.minusHours(10), now.minusHours(6), now.minusHours(8));
        // resolved in 8h, after its SLA
        Ticket late = ticket(customer, busyAgent, Status.RESOLVED, Priority.HIGH,
                now.minusHours(10), now.minusHours(6), now.minusHours(2));
        // cancelled tickets never count for resolution times, even with a resolvedAt
        ticket(customer, null, Status.CANCELLED, Priority.MEDIUM, now.minusHours(3), now.plusHours(21), now.minusHours(1));

        worklog(freeAgent, closed, 30);
        worklog(freeAgent, closed, 15);
        worklog(busyAgent, late, 20);

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void summary_countsTicketsByStatusAndPriority() {
        ReportSummaryResponse report = reportService.getSummary();

        assertThat(report.totalTickets()).isEqualTo(5);
        assertThat(report.byStatus()).containsEntry(Status.NEW, 1L).containsEntry(Status.IN_PROGRESS, 1L)
                .containsEntry(Status.WAITING_FOR_CUSTOMER, 0L).containsEntry(Status.RESOLVED, 1L)
                .containsEntry(Status.CLOSED, 1L).containsEntry(Status.CANCELLED, 1L);
        assertThat(report.byPriority()).containsEntry(Priority.HIGH, 2L).containsEntry(Priority.MEDIUM, 2L)
                .containsEntry(Priority.LOW, 1L);
    }

    @Test
    void summary_countsOnlyOpenTicketsPastTheirSlaAsBreached() {
        ReportSummaryResponse report = reportService.getSummary();

        assertThat(report.openTickets()).isEqualTo(2);
        assertThat(report.openSlaBreached()).isEqualTo(1);
    }

    @Test
    void summary_computesSlaComplianceAndAverageResolutionTime() {
        ReportSummaryResponse report = reportService.getSummary();

        assertThat(report.resolvedWithTimestamp()).isEqualTo(2);   // the cancelled ticket is left out
        assertThat(report.slaCompliancePercent()).isEqualTo(50.0); // one on time, one late
        assertThat(report.averageResolutionMinutes()).isEqualTo(300L); // (120 + 480) / 2
    }

    @Test
    void summary_listsOnlyAgentsWithTheirWorkload() {
        ReportSummaryResponse report = reportService.getSummary();

        assertThat(report.agents())
                .extracting(AgentStats::fullName, AgentStats::available, AgentStats::openTickets,
                        AgentStats::resolvedTickets, AgentStats::worklogMinutes)
                .containsExactly(
                        tuple("Ayşe Agent", true, 1L, 1L, 45L),
                        tuple("Bora Agent", false, 0L, 1L, 20L));
    }

    private User user(String username, String fullName, User.Role role, boolean available) {
        return User.builder().keycloakId("kc-" + username).username(username).fullName(fullName)
                .email(username + "@test.local").role(role).available(available).build();
    }

    private Ticket ticket(User owner, User assignee, Status status, Priority priority,
                          LocalDateTime createdAt, LocalDateTime slaTarget, LocalDateTime resolvedAt) {
        Ticket ticket = ticketRepository.save(Ticket.builder().title("Report test").description("d")
                .createdBy(owner).assignedTo(assignee).status(status).priority(priority)
                .slaTargetDate(slaTarget).resolvedAt(resolvedAt).build());
        entityManager.flush();
        // created_at is filled by @CreationTimestamp, so move it with SQL
        entityManager.createNativeQuery("update tickets set created_at = :createdAt where id = :id")
                .setParameter("createdAt", createdAt).setParameter("id", ticket.getId()).executeUpdate();
        return ticket;
    }

    private void worklog(User agent, Ticket ticket, long minutes) {
        worklogRepository.save(Worklog.builder().agent(agent).ticket(ticket).timeSpent(minutes).description("w").build());
    }
}
