package com.aytekaksu.ticketflow.notification;

import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static com.aytekaksu.ticketflow.support.Fixtures.ticket;
import static com.aytekaksu.ticketflow.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SlaBreachNotifierTest {

    TicketRepository ticketRepository = mock(TicketRepository.class);
    UserRepository userRepository = mock(UserRepository.class);
    NotificationMailer mailer = mock(NotificationMailer.class);
    SlaBreachNotifier notifier = new SlaBreachNotifier(ticketRepository, userRepository, mailer);

    User manager = user(20, User.Role.ITSM_MANAGER);
    User agent = user(10, User.Role.ITSM_AGENT);
    User customer = user(1, User.Role.ITSM_USER);
    Ticket assigned = ticket("aaaaaaaa-1", customer, Status.IN_PROGRESS, agent);
    Ticket unassigned = ticket("bbbbbbbb-2", customer, Status.NEW, null);

    @BeforeEach void setUp() {
        assigned.setSlaTargetDate(LocalDateTime.now().minusHours(2));
        unassigned.setSlaTargetDate(LocalDateTime.now().minusMinutes(5));
        when(mailer.ticketLink(anyString())).thenAnswer(i -> "http://app/tickets/" + i.getArgument(0));
        when(userRepository.findByRoleOrderByFullNameAsc(User.Role.ITSM_MANAGER)).thenReturn(List.of(manager));
    }

    @Test void noBreaches_sendsNothing() {
        when(ticketRepository.findUnnotifiedSlaBreaches(any(), any())).thenReturn(List.of());

        notifier.notifyBreaches();

        verify(mailer, never()).send(anyString(), anyString(), anyString());
    }

    @Test void breaches_mailManagersOnceAndAssignedAgents_thenMarkTickets() {
        when(ticketRepository.findUnnotifiedSlaBreaches(any(), any())).thenReturn(List.of(assigned, unassigned));
        when(mailer.send(anyString(), anyString(), anyString())).thenReturn(true);

        notifier.notifyBreaches();

        ArgumentCaptor<String> subject = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(mailer).send(eq(manager.getEmail()), subject.capture(), body.capture());
        assertThat(subject.getValue()).contains("2 bilet");
        assertThat(body.getValue()).contains("#aaaaaaaa").contains("#bbbbbbbb").contains("atanmadı");
        verify(mailer).send(eq(agent.getEmail()), anyString(), anyString());
        assertThat(assigned.getSlaBreachNotifiedAt()).isNotNull();
        assertThat(unassigned.getSlaBreachNotifiedAt()).isNotNull();
    }

    @Test void managerMailFails_ticketsStayUnmarkedForRetry() {
        when(ticketRepository.findUnnotifiedSlaBreaches(any(), any())).thenReturn(List.of(assigned));
        when(mailer.send(anyString(), anyString(), anyString())).thenReturn(false);

        notifier.notifyBreaches();

        assertThat(assigned.getSlaBreachNotifiedAt()).isNull();
        verify(mailer, never()).send(eq(agent.getEmail()), anyString(), anyString());
    }

    @Test void noManagers_ticketsStayUnmarked() {
        when(ticketRepository.findUnnotifiedSlaBreaches(any(), any())).thenReturn(List.of(assigned));
        when(userRepository.findByRoleOrderByFullNameAsc(User.Role.ITSM_MANAGER)).thenReturn(List.of());

        notifier.notifyBreaches();

        verifyNoInteractions(mailer);
        assertThat(assigned.getSlaBreachNotifiedAt()).isNull();
    }
}
