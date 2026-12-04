package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.dto.request.CreateTicketRequest;
import com.aytekaksu.ticketflow.dto.request.UpdateTicketRequest;
import com.aytekaksu.ticketflow.entity.Product;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.Ticket.Priority;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.BusinessRuleViolationException;
import com.aytekaksu.ticketflow.exception.ForbiddenException;
import com.aytekaksu.ticketflow.mapper.TicketMapper;
import com.aytekaksu.ticketflow.repository.ProductRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.UserService;
import com.aytekaksu.ticketflow.service.impl.TicketServiceImpl;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.kie.api.runtime.KieContainer;

import java.util.Optional;

import static com.aytekaksu.ticketflow.support.Fixtures.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TicketUpdateCancelTest {
    TicketRepository ticketRepository = mock(TicketRepository.class);
    ProductRepository productRepository = mock(ProductRepository.class);
    UserService userService = mock(UserService.class);
    TicketAccessService access = mock(TicketAccessService.class);
    TicketMapper mapper = mock(TicketMapper.class);
    TicketServiceImpl service;

    User customer = user(1, User.Role.ITSM_USER);
    User otherCustomer = user(2, User.Role.ITSM_USER);
    User agent = user(10, User.Role.ITSM_AGENT);
    User admin = user(30, User.Role.ITSM_ADMIN);

    @BeforeEach void setUp() {
        KieContainer kie = mock(KieContainer.class, RETURNS_DEEP_STUBS);
        service = new TicketServiceImpl(ticketRepository, mock(UserRepository.class), userService,
                productRepository, mapper, kie, access, mock(ApplicationEventPublisher.class));
        when(ticketRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @AfterEach void clear() { logout(); }

    private Ticket givenTicket(Status status, User assignee) {
        Ticket t = ticket("T", customer, status, assignee);
        when(access.getAccessibleTicket("T")).thenReturn(t);
        when(access.isOwner(eq(t), any())).thenAnswer(i -> ((User) i.getArgument(1)).getId().equals(customer.getId()));
        return t;
    }

    private UpdateTicketRequest req(Priority p, Status s, Long productId) {
        return new UpdateTicketRequest("new title", p, s, "new desc", null, productId);
    }

    // ---- status transitions (staff) ----
    @ParameterizedTest
    @CsvSource({"IN_PROGRESS,WAITING_FOR_CUSTOMER", "IN_PROGRESS,RESOLVED", "WAITING_FOR_CUSTOMER,IN_PROGRESS",
                "WAITING_FOR_CUSTOMER,RESOLVED", "RESOLVED,CLOSED"})
    void allowedTransitions(Status from, Status to) {
        loginWithRoles("kc-10", "ITSM_AGENT");
        when(userService.getCurrentUser()).thenReturn(agent);
        Ticket t = givenTicket(from, agent);
        service.updateTicket("T", req(Priority.HIGH, to, null));
        assertThat(t.getStatus()).isEqualTo(to);
    }

    @ParameterizedTest
    @CsvSource({"NEW,IN_PROGRESS", "NEW,RESOLVED", "IN_PROGRESS,CLOSED", "IN_PROGRESS,NEW", "RESOLVED,IN_PROGRESS",
                "IN_PROGRESS,CANCELLED"})
    void forbiddenTransitions(Status from, Status to) {
        loginWithRoles("kc-10", "ITSM_AGENT");
        when(userService.getCurrentUser()).thenReturn(agent);
        Ticket t = givenTicket(from, from == Status.NEW ? null : agent);
        assertThatThrownBy(() -> service.updateTicket("T", req(Priority.HIGH, to, null)))
                .isInstanceOf(BusinessRuleViolationException.class);
        assertThat(t.getStatus()).isEqualTo(from);
    }

    @Test void closedAndCancelledTicketsAreReadOnly() {
        loginWithRoles("kc-30", "ITSM_ADMIN");
        when(userService.getCurrentUser()).thenReturn(admin);
        for (Status s : new Status[]{Status.CLOSED, Status.CANCELLED}) {
            Ticket t = givenTicket(s, agent);
            assertThatThrownBy(() -> service.updateTicket("T", req(Priority.LOW, null, null)))
                    .isInstanceOf(BusinessRuleViolationException.class);
            assertThat(t.getTitle()).isEqualTo("t");
        }
    }

    // ---- standard user restrictions ----
    @Test void userCanEditTextButNotPriorityOrStatus() {
        loginWithRoles("kc-1", "ITSM_USER");
        when(userService.getCurrentUser()).thenReturn(customer);
        Ticket t = givenTicket(Status.IN_PROGRESS, agent);
        service.updateTicket("T", req(Priority.LOW, Status.RESOLVED, null));
        assertThat(t.getTitle()).isEqualTo("new title");
        assertThat(t.getDescription()).isEqualTo("new desc");
        assertThat(t.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(t.getStatus()).isEqualTo(Status.IN_PROGRESS);
    }

    @Test void userCannotLinkSomeoneElsesProduct() {
        loginWithRoles("kc-1", "ITSM_USER");
        when(userService.getCurrentUser()).thenReturn(customer);
        givenTicket(Status.IN_PROGRESS, agent);
        when(productRepository.findById(5L)).thenReturn(Optional.of(Product.builder().id(5L).owner(otherCustomer).build()));
        assertThatThrownBy(() -> service.updateTicket("T", req(null, null, 5L))).isInstanceOf(ForbiddenException.class);
    }

    @Test void userCanLinkOwnProduct_andStaffCanLinkAny() {
        Product own = Product.builder().id(5L).owner(customer).build();
        Product unowned = Product.builder().id(6L).build();
        when(productRepository.findById(5L)).thenReturn(Optional.of(own));
        when(productRepository.findById(6L)).thenReturn(Optional.of(unowned));

        loginWithRoles("kc-1", "ITSM_USER");
        when(userService.getCurrentUser()).thenReturn(customer);
        Ticket t = givenTicket(Status.IN_PROGRESS, agent);
        service.updateTicket("T", req(null, null, 5L));
        assertThat(t.getProduct()).isSameAs(own);

        loginWithRoles("kc-10", "ITSM_AGENT");
        when(userService.getCurrentUser()).thenReturn(agent);
        service.updateTicket("T", req(null, null, 6L));
        assertThat(t.getProduct()).isSameAs(unowned);
    }

    @Test void userCannotCreateTicketWithSomeoneElsesProduct() {
        loginWithRoles("kc-1", "ITSM_USER");
        when(userService.getCurrentUser()).thenReturn(customer);
        when(mapper.toEntity(any())).thenReturn(new Ticket());
        when(productRepository.findById(5L)).thenReturn(Optional.of(Product.builder().id(5L).owner(otherCustomer).build()));
        assertThatThrownBy(() -> service.createTicket(new CreateTicketRequest("t", Priority.LOW, "d", 5L)))
                .isInstanceOf(ForbiddenException.class);
        verify(ticketRepository, never()).save(any());
    }

    // ---- cancel (soft delete) ----
    @Test void ownerCancelsTicket_recordIsKept() {
        loginWithRoles("kc-1", "ITSM_USER");
        when(userService.getCurrentUser()).thenReturn(customer);
        Ticket t = givenTicket(Status.IN_PROGRESS, agent);
        service.cancelTicket("T");
        assertThat(t.getStatus()).isEqualTo(Status.CANCELLED);
        verify(ticketRepository).save(t);
        verify(ticketRepository, never()).delete(any());
    }

    @Test void adminCanCancelAnyTicket() {
        loginWithRoles("kc-30", "ITSM_ADMIN");
        when(userService.getCurrentUser()).thenReturn(admin);
        Ticket t = givenTicket(Status.NEW, null);
        service.cancelTicket("T");
        assertThat(t.getStatus()).isEqualTo(Status.CANCELLED);
    }

    @Test void agentWhoIsNotOwnerCannotCancel() {
        loginWithRoles("kc-10", "ITSM_AGENT");
        when(userService.getCurrentUser()).thenReturn(agent);
        Ticket t = givenTicket(Status.IN_PROGRESS, agent);
        assertThatThrownBy(() -> service.cancelTicket("T")).isInstanceOf(ForbiddenException.class);
        assertThat(t.getStatus()).isEqualTo(Status.IN_PROGRESS);
    }

    @Test void cannotCancelResolvedClosedOrCancelled() {
        loginWithRoles("kc-1", "ITSM_USER");
        when(userService.getCurrentUser()).thenReturn(customer);
        for (Status s : new Status[]{Status.RESOLVED, Status.CLOSED, Status.CANCELLED}) {
            givenTicket(s, agent);
            assertThatThrownBy(() -> service.cancelTicket("T")).isInstanceOf(BusinessRuleViolationException.class);
        }
    }
}
