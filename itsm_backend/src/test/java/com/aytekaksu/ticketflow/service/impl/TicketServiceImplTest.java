package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.Ticket.Priority;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.BusinessRuleViolationException;
import com.aytekaksu.ticketflow.mapper.TicketMapper;
import com.aytekaksu.ticketflow.repository.ProductRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.UserService;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.kie.api.runtime.KieContainer;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceImplTest {

    @Mock private TicketRepository ticketRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserService userService;
    @Mock private ProductRepository productRepository;
    @Mock private TicketMapper ticketMapper;
    @Mock private KieContainer kieContainer;
    @Mock private TicketAccessService ticketAccessService;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private TicketServiceImpl ticketService;

    // REQ-FUNC-004: only available agents can take tickets from the pool
    @Test
    void claimTicket_whenAgentIsUnavailable_throwsAndDoesNotSave() {
        // Given
        User busyAgent = User.builder()
                .id(10L)
                .role(User.Role.ITSM_AGENT)
                .available(false)
                .build();
        Ticket poolTicket = Ticket.builder()
                .uuid("ticket-1")
                .priority(Priority.MEDIUM)
                .status(Status.NEW)      // must be a real pool ticket, otherwise the
                .assignedTo(null)        // earlier "not in pool" check would throw instead
                .build();
        when(userService.getCurrentUser()).thenReturn(busyAgent);
        when(ticketRepository.findByUuid("ticket-1")).thenReturn(Optional.of(poolTicket));

        // When
        BusinessRuleViolationException ex = assertThrows(BusinessRuleViolationException.class,
                () -> ticketService.claimTicket("ticket-1"));

        // Then
        assertThat(ex.getMessage()).contains("Müsait olmadığınız");
        assertThat(poolTicket.getAssignedTo()).isNull();
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void assignTicket_whenAgentIsUnavailable_throwsAndDoesNotSave() {
        // Given
        User manager = User.builder()
                .id(11L)
                .role(User.Role.ITSM_MANAGER)
                .build();
        User busyAgent = User.builder()
                .id(10L)
                .role(User.Role.ITSM_AGENT)
                .available(false)
                .build();
        Ticket poolTicket = Ticket.builder()
                .uuid("ticket-2")
                .priority(Priority.MEDIUM)
                .status(Status.NEW)
                .assignedTo(null)
                .build();
        when(userService.getCurrentUser()).thenReturn(manager);
        when(userRepository.findById(10L)).thenReturn(Optional.of(busyAgent));
        when(ticketRepository.findByUuid("ticket-2")).thenReturn(Optional.of(poolTicket));

        // When
        BusinessRuleViolationException ex = assertThrows(BusinessRuleViolationException.class,
                () -> ticketService.assignTicket("ticket-2", busyAgent.getId()));

        // Then
        assertThat(ex.getMessage()).contains("müsait değil");
        assertThat(poolTicket.getAssignedTo()).isNull();
        verify(ticketRepository, never()).save(any());
    }
}
