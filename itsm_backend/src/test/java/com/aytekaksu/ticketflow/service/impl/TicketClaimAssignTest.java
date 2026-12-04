package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.config.DroolsConfig;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.BusinessRuleViolationException;
import com.aytekaksu.ticketflow.exception.ForbiddenException;
import com.aytekaksu.ticketflow.exception.ValidationException;
import com.aytekaksu.ticketflow.mapper.TicketMapper;
import com.aytekaksu.ticketflow.repository.ProductRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.UserService;
import com.aytekaksu.ticketflow.service.impl.TicketServiceImpl;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kie.api.runtime.KieContainer;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static com.aytekaksu.ticketflow.support.Fixtures.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Uses the REAL Drools rules (sla-rules.drl) to check NEW -> IN_PROGRESS on assignment. */
class TicketClaimAssignTest {
    static KieContainer kieContainer;

    TicketRepository ticketRepository = mock(TicketRepository.class);
    UserRepository userRepository = mock(UserRepository.class);
    UserService userService = mock(UserService.class);
    TicketAccessService access = mock(TicketAccessService.class);
    TicketServiceImpl service;

    User agent = user(10, User.Role.ITSM_AGENT);
    User otherAgent = user(11, User.Role.ITSM_AGENT);
    User manager = user(20, User.Role.ITSM_MANAGER);
    User customer = user(1, User.Role.ITSM_USER);

    @BeforeAll static void drools() {
        DroolsConfig cfg = new DroolsConfig();
        ReflectionTestUtils.setField(cfg, "rulesPath", "rules/sla-rules.drl");
        kieContainer = cfg.kieContainer();
    }

    @BeforeEach void setUp() {
        service = new TicketServiceImpl(ticketRepository, userRepository, userService,
                mock(ProductRepository.class), mock(TicketMapper.class), kieContainer, access, mock(ApplicationEventPublisher.class));
        when(ticketRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @AfterEach void clear() { logout(); }

    // ---- claim ----
    @Test void agentClaimsPoolTicket_becomesInProgress() {
        Ticket t = ticket("T", customer, Ticket.Status.NEW, null);
        when(userService.getCurrentUser()).thenReturn(agent);
        when(ticketRepository.findByUuid("T")).thenReturn(Optional.of(t));
        service.claimTicket("T");
        assertThat(t.getAssignedTo()).isSameAs(agent);
        assertThat(t.getStatus()).isEqualTo(Ticket.Status.IN_PROGRESS);
    }

    @Test void userWithAgentAndManagerRolesCanClaim() {
        // Previously failed: @PreAuthorize passed (token) but the service rejected the DB role MANAGER
        Ticket t = ticket("T", customer, Ticket.Status.NEW, null);
        when(userService.getCurrentUser()).thenReturn(manager);
        when(ticketRepository.findByUuid("T")).thenReturn(Optional.of(t));
        assertThatCode(() -> service.claimTicket("T")).doesNotThrowAnyException();
    }

    @Test void cannotClaimTicketAssignedToSomeoneElse() {
        Ticket t = ticket("T", customer, Ticket.Status.NEW, otherAgent);
        when(userService.getCurrentUser()).thenReturn(agent);
        when(ticketRepository.findByUuid("T")).thenReturn(Optional.of(t));
        assertThatThrownBy(() -> service.claimTicket("T")).isInstanceOf(BusinessRuleViolationException.class);
        assertThat(t.getAssignedTo()).isSameAs(otherAgent);
    }

    @Test void cannotClaimClosedTicket() {
        Ticket t = ticket("T", customer, Ticket.Status.CLOSED, null);
        when(userService.getCurrentUser()).thenReturn(agent);
        when(ticketRepository.findByUuid("T")).thenReturn(Optional.of(t));
        assertThatThrownBy(() -> service.claimTicket("T")).isInstanceOf(BusinessRuleViolationException.class);
    }

    // ---- assign ----
    @Test void managerAssignsToAgent_becomesInProgress() {
        Ticket t = ticket("T", customer, Ticket.Status.NEW, null);
        when(userService.getCurrentUser()).thenReturn(manager);
        when(ticketRepository.findByUuid("T")).thenReturn(Optional.of(t));
        when(userRepository.findById(10L)).thenReturn(Optional.of(agent));
        service.assignTicket("T", 10L);
        assertThat(t.getAssignedTo()).isSameAs(agent);
        assertThat(t.getStatus()).isEqualTo(Ticket.Status.IN_PROGRESS);
    }

    @Test void cannotAssignToNonAgent() {
        Ticket t = ticket("T", customer, Ticket.Status.NEW, null);
        when(userService.getCurrentUser()).thenReturn(manager);
        when(ticketRepository.findByUuid("T")).thenReturn(Optional.of(t));
        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        assertThatThrownBy(() -> service.assignTicket("T", 1L)).isInstanceOf(ValidationException.class);
        assertThat(t.getAssignedTo()).isNull();
    }

    @Test void cannotAssignResolvedOrCancelledTicket() {
        for (Ticket.Status s : new Ticket.Status[]{Ticket.Status.RESOLVED, Ticket.Status.CANCELLED}) {
            Ticket t = ticket("T", customer, s, null);
            when(userService.getCurrentUser()).thenReturn(manager);
            when(ticketRepository.findByUuid("T")).thenReturn(Optional.of(t));
            assertThatThrownBy(() -> service.assignTicket("T", 10L)).isInstanceOf(BusinessRuleViolationException.class);
        }
    }

    @Test void getTicketDelegatesToAccessCheck() {
        when(access.getAccessibleTicket("T")).thenThrow(new ForbiddenException());
        assertThatThrownBy(() -> service.getTicketByUuid("T")).isInstanceOf(ForbiddenException.class);
    }
}
