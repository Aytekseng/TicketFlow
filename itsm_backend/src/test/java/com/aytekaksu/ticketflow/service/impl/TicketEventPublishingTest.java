package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.config.DroolsConfig;
import com.aytekaksu.ticketflow.dto.request.UpdateTicketRequest;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.event.TicketEvent;
import com.aytekaksu.ticketflow.event.TicketEventType;
import com.aytekaksu.ticketflow.exception.BusinessRuleViolationException;
import com.aytekaksu.ticketflow.mapper.TicketMapper;
import com.aytekaksu.ticketflow.repository.ProductRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kie.api.runtime.KieContainer;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static com.aytekaksu.ticketflow.support.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The service announces each change with the right event type and status snapshot. */
class TicketEventPublishingTest {
    static KieContainer kieContainer;

    TicketRepository ticketRepository = mock(TicketRepository.class);
    UserRepository userRepository = mock(UserRepository.class);
    UserService userService = mock(UserService.class);
    TicketAccessService access = mock(TicketAccessService.class);
    ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
    TicketServiceImpl service;

    User customer = user(1, User.Role.ITSM_USER);
    User agent = user(10, User.Role.ITSM_AGENT);
    User manager = user(20, User.Role.ITSM_MANAGER);

    @BeforeAll static void drools() {
        DroolsConfig cfg = new DroolsConfig();
        ReflectionTestUtils.setField(cfg, "rulesPath", "rules/sla-rules.drl");
        kieContainer = cfg.kieContainer();
    }

    @BeforeEach void setUp() {
        service = new TicketServiceImpl(ticketRepository, userRepository, userService,
                mock(ProductRepository.class), mock(TicketMapper.class), kieContainer, access, publisher);
        when(ticketRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @AfterEach void clear() { logout(); }

    private TicketEvent publishedEvent() {
        ArgumentCaptor<TicketEvent> captor = ArgumentCaptor.forClass(TicketEvent.class);
        verify(publisher).publishEvent(captor.capture());
        return captor.getValue();
    }

    @Test void claim_publishesClaimedEventWithStatusChange() {
        Ticket t = ticket("T", customer, Status.NEW, null);
        when(userService.getCurrentUser()).thenReturn(agent);
        when(ticketRepository.findByUuid("T")).thenReturn(Optional.of(t));

        service.claimTicket("T");

        TicketEvent event = publishedEvent();
        assertThat(event.type()).isEqualTo(TicketEventType.CLAIMED);
        assertThat(event.previousStatus()).isEqualTo(Status.NEW);
        assertThat(event.status()).isEqualTo(Status.IN_PROGRESS);
        assertThat(event.actor().id()).isEqualTo(10L);
        assertThat(event.assignee().email()).isEqualTo(agent.getEmail());
        assertThat(event.owner().email()).isEqualTo(customer.getEmail());
    }

    @Test void assign_publishesAssignedEventWithManagerAsActor() {
        Ticket t = ticket("T", customer, Status.NEW, null);
        when(userService.getCurrentUser()).thenReturn(manager);
        when(ticketRepository.findByUuid("T")).thenReturn(Optional.of(t));
        when(userRepository.findById(10L)).thenReturn(Optional.of(agent));

        service.assignTicket("T", 10L);

        TicketEvent event = publishedEvent();
        assertThat(event.type()).isEqualTo(TicketEventType.ASSIGNED);
        assertThat(event.actor().id()).isEqualTo(20L);
        assertThat(event.assignee().id()).isEqualTo(10L);
    }

    @Test void statusChange_publishesStatusChangedEvent_otherEditsPublishUpdated() {
        loginWithRoles("kc-10", "ITSM_AGENT");
        Ticket t = ticket("T", customer, Status.IN_PROGRESS, agent);
        when(access.getAccessibleTicket("T")).thenReturn(t);
        when(userService.getCurrentUser()).thenReturn(agent);

        service.updateTicket("T", new UpdateTicketRequest("t", null, Status.RESOLVED, "d", null, null));
        TicketEvent event = publishedEvent();
        assertThat(event.type()).isEqualTo(TicketEventType.STATUS_CHANGED);
        assertThat(event.previousStatus()).isEqualTo(Status.IN_PROGRESS);
        assertThat(event.status()).isEqualTo(Status.RESOLVED);

        Ticket other = ticket("U", customer, Status.IN_PROGRESS, agent);
        when(access.getAccessibleTicket("U")).thenReturn(other);
        ArgumentCaptor<TicketEvent> captor = ArgumentCaptor.forClass(TicketEvent.class);
        service.updateTicket("U", new UpdateTicketRequest("new title", null, null, "d", null, null));
        verify(publisher, org.mockito.Mockito.times(2)).publishEvent(captor.capture());
        assertThat(captor.getAllValues().get(1).type()).isEqualTo(TicketEventType.UPDATED);
    }

    @Test void cancel_publishesCancelledEventWithPreviousStatus() {
        Ticket t = ticket("T", customer, Status.NEW, null);
        when(access.getAccessibleTicket("T")).thenReturn(t);
        when(access.isOwner(t, customer)).thenReturn(true);
        when(userService.getCurrentUser()).thenReturn(customer);

        service.cancelTicket("T");

        TicketEvent event = publishedEvent();
        assertThat(event.type()).isEqualTo(TicketEventType.CANCELLED);
        assertThat(event.previousStatus()).isEqualTo(Status.NEW);
        assertThat(event.status()).isEqualTo(Status.CANCELLED);
    }

    @Test void rejectedOperation_publishesNothing() {
        Ticket t = ticket("T", customer, Status.CLOSED, agent);
        when(userService.getCurrentUser()).thenReturn(agent);
        when(ticketRepository.findByUuid("T")).thenReturn(Optional.of(t));

        assertThatThrownBy(() -> service.claimTicket("T")).isInstanceOf(BusinessRuleViolationException.class);
        verify(publisher, never()).publishEvent(any());
    }
}
