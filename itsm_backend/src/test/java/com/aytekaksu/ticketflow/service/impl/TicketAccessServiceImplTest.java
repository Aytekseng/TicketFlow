package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.ForbiddenException;
import com.aytekaksu.ticketflow.exception.ResourceNotFoundException;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.service.UserService;
import com.aytekaksu.ticketflow.service.impl.TicketAccessServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.aytekaksu.ticketflow.support.Fixtures.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketAccessServiceImplTest {
    @Mock TicketRepository ticketRepository;
    @Mock UserService userService;
    @InjectMocks TicketAccessServiceImpl service;

    User owner = user(1, User.Role.ITSM_USER);
    User otherUser = user(2, User.Role.ITSM_USER);
    Ticket ticket = ticket("T1", owner, Ticket.Status.NEW, null);

    @AfterEach void clear() { logout(); }

    @Test void ownerCanAccess() {
        loginWithRoles("kc-1", "ITSM_USER");
        when(ticketRepository.findByUuid("T1")).thenReturn(Optional.of(ticket));
        when(userService.getCurrentUser()).thenReturn(owner);
        assertThat(service.getAccessibleTicket("T1")).isSameAs(ticket);
    }

    @Test void otherUserIsForbidden() {
        loginWithRoles("kc-2", "ITSM_USER");
        when(ticketRepository.findByUuid("T1")).thenReturn(Optional.of(ticket));
        when(userService.getCurrentUser()).thenReturn(otherUser);
        assertThatThrownBy(() -> service.getAccessibleTicket("T1")).isInstanceOf(ForbiddenException.class);
    }

    @Test void staffRoleFromTokenCanAccessAnyTicket() {
        for (String role : new String[]{"ITSM_AGENT", "ITSM_MANAGER", "ITSM_ADMIN"}) {
            loginWithRoles("kc-9", role);
            // DB role is deliberately stale (ITSM_USER): the decision must come from the token
            assertThatCode(() -> service.checkAccess(ticket, user(9, User.Role.ITSM_USER))).doesNotThrowAnyException();
        }
    }

    @Test void staleStaffRoleInDbDoesNotGrantAccess() {
        loginWithRoles("kc-9", "ITSM_USER");   // token says USER, DB still says AGENT
        assertThatThrownBy(() -> service.checkAccess(ticket, user(9, User.Role.ITSM_AGENT))).isInstanceOf(ForbiddenException.class);
    }

    @Test void missingTicketIsNotFound() {
        when(ticketRepository.findByUuid("X")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getAccessibleTicket("X")).isInstanceOf(ResourceNotFoundException.class);
    }
}
