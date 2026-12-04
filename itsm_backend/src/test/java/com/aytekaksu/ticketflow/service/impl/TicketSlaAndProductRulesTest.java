package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.config.DroolsConfig;
import com.aytekaksu.ticketflow.dto.request.CommentRequest;
import com.aytekaksu.ticketflow.dto.request.UpdateTicketRequest;
import com.aytekaksu.ticketflow.entity.Product;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.BusinessRuleViolationException;
import com.aytekaksu.ticketflow.mapper.CommentMapper;
import com.aytekaksu.ticketflow.mapper.TicketMapper;
import com.aytekaksu.ticketflow.repository.CommentRepository;
import com.aytekaksu.ticketflow.repository.ProductRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.UserService;
import com.aytekaksu.ticketflow.service.impl.CommentServiceImpl;
import com.aytekaksu.ticketflow.service.impl.TicketServiceImpl;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kie.api.runtime.KieContainer;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static com.aytekaksu.ticketflow.support.Fixtures.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TicketSlaAndProductRulesTest {
    static KieContainer kieContainer;

    TicketRepository ticketRepository = mock(TicketRepository.class);
    UserRepository userRepository = mock(UserRepository.class);
    ProductRepository productRepository = mock(ProductRepository.class);
    UserService userService = mock(UserService.class);
    TicketAccessService access = mock(TicketAccessService.class);
    TicketServiceImpl service;

    User agent = user(10, User.Role.ITSM_AGENT);
    User customer = user(1, User.Role.ITSM_USER);

    @BeforeAll static void drools() {
        DroolsConfig cfg = new DroolsConfig();
        ReflectionTestUtils.setField(cfg, "rulesPath", "rules/sla-rules.drl");
        kieContainer = cfg.kieContainer();
    }

    @BeforeEach void setUp() {
        service = new TicketServiceImpl(ticketRepository, userRepository, userService,
                productRepository, mock(TicketMapper.class), kieContainer, access, mock(ApplicationEventPublisher.class));
        when(ticketRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @AfterEach void clear() { logout(); }

    private Ticket openTicket(Ticket.Status status) {
        Ticket t = ticket("T", customer, status, agent);
        t.setCreatedAt(LocalDateTime.of(2026, 1, 1, 8, 0));
        t.setSlaTargetDate(t.getCreatedAt().plusHours(4));
        return t;
    }

    private UpdateTicketRequest req(Ticket.Priority p, Ticket.Status s, Long productId) {
        return new UpdateTicketRequest("t", p, s, "d", null, productId);
    }

    // ---- SLA ----
    @Test void priorityChange_recalculatesSlaFromCreation() {
        Ticket t = openTicket(Ticket.Status.IN_PROGRESS);
        loginWithRoles("kc-10", "ITSM_AGENT");
        when(access.getAccessibleTicket("T")).thenReturn(t);
        when(userService.getCurrentUser()).thenReturn(agent);
        service.updateTicket("T", req(Ticket.Priority.LOW, null, null));
        assertThat(t.getSlaTargetDate()).isEqualTo(LocalDateTime.of(2026, 1, 3, 8, 0));
    }

    @Test void samePriority_keepsSla() {
        Ticket t = openTicket(Ticket.Status.IN_PROGRESS);
        LocalDateTime before = t.getSlaTargetDate();
        loginWithRoles("kc-10", "ITSM_AGENT");
        when(access.getAccessibleTicket("T")).thenReturn(t);
        when(userService.getCurrentUser()).thenReturn(agent);
        service.updateTicket("T", req(Ticket.Priority.HIGH, null, null));
        assertThat(t.getSlaTargetDate()).isEqualTo(before);
    }

    @Test void userPriorityIgnored_andNullPriorityAllowed() {
        Ticket t = openTicket(Ticket.Status.IN_PROGRESS);
        loginWithRoles("kc-1", "ITSM_USER");
        when(access.getAccessibleTicket("T")).thenReturn(t);
        when(userService.getCurrentUser()).thenReturn(customer);
        service.updateTicket("T", req(null, null, null));
        assertThat(t.getPriority()).isEqualTo(Ticket.Priority.HIGH);
    }

    @Test void resolving_setsResolvedAt() {
        Ticket t = openTicket(Ticket.Status.IN_PROGRESS);
        loginWithRoles("kc-10", "ITSM_AGENT");
        when(access.getAccessibleTicket("T")).thenReturn(t);
        when(userService.getCurrentUser()).thenReturn(agent);
        service.updateTicket("T", req(null, Ticket.Status.RESOLVED, null));
        assertThat(t.getResolvedAt()).isNotNull();
    }

    @Test void slaBreached_cases() {
        Ticket open = openTicket(Ticket.Status.IN_PROGRESS);           // target 2026-01-01 12:00, now is later
        assertThat(open.isSlaBreached()).isTrue();
        Ticket future = openTicket(Ticket.Status.IN_PROGRESS);
        future.setSlaTargetDate(LocalDateTime.now().plusHours(1));
        assertThat(future.isSlaBreached()).isFalse();
        Ticket onTime = openTicket(Ticket.Status.RESOLVED);
        onTime.setResolvedAt(onTime.getSlaTargetDate().minusMinutes(1));
        assertThat(onTime.isSlaBreached()).isFalse();
        Ticket late = openTicket(Ticket.Status.CLOSED);
        late.setResolvedAt(late.getSlaTargetDate().plusMinutes(1));
        assertThat(late.isSlaBreached()).isTrue();
        Ticket legacy = openTicket(Ticket.Status.CLOSED);                // resolved before V5
        assertThat(legacy.isSlaBreached()).isFalse();
        Ticket cancelled = openTicket(Ticket.Status.CANCELLED);
        assertThat(cancelled.isSlaBreached()).isFalse();
    }

    // ---- Product link ----
    @Test void nullProduct_removesProduct() {
        Ticket t = openTicket(Ticket.Status.IN_PROGRESS);
        t.setProduct(Product.builder().id(5L).build());
        loginWithRoles("kc-10", "ITSM_AGENT");
        when(access.getAccessibleTicket("T")).thenReturn(t);
        when(userService.getCurrentUser()).thenReturn(agent);
        service.updateTicket("T", req(null, null, null));
        assertThat(t.getProduct()).isNull();
    }

    @Test void userKeepsStaffLinkedProduct_withoutOwnershipError() {
        Ticket t = openTicket(Ticket.Status.IN_PROGRESS);
        Product notOwned = Product.builder().id(5L).owner(agent).build();
        t.setProduct(notOwned);
        loginWithRoles("kc-1", "ITSM_USER");
        when(access.getAccessibleTicket("T")).thenReturn(t);
        when(userService.getCurrentUser()).thenReturn(customer);
        assertThatCode(() -> service.updateTicket("T", req(null, null, 5L))).doesNotThrowAnyException();
        assertThat(t.getProduct()).isSameAs(notOwned);
    }

    @Test void outOfWarranty() {
        assertThat(Product.builder().warrantyEndDate(LocalDateTime.now().minusDays(1)).build().isOutOfWarranty()).isTrue();
        assertThat(Product.builder().warrantyEndDate(LocalDateTime.now().plusDays(1)).build().isOutOfWarranty()).isFalse();
    }

    // ---- Availability ----


    @Test void newUsersAreAvailableByDefault() {
        assertThat(user(99, User.Role.ITSM_AGENT).isAvailable()).isTrue();
    }

    // ---- Final tickets ----
    @Test void cannotCommentOnClosedTicket() {
        CommentRepository repo = mock(CommentRepository.class);
        CommentServiceImpl comments = new CommentServiceImpl(repo, mock(CommentMapper.class), userService, access);
        Ticket t = ticket("T", customer, Ticket.Status.CLOSED, agent);
        loginWithRoles("kc-1", "ITSM_USER");
        when(access.getAccessibleTicket("T")).thenReturn(t);
        when(userService.getCurrentUser()).thenReturn(customer);
        assertThatThrownBy(() -> comments.addCommentToTicket("T", new CommentRequest("x", false)))
                .isInstanceOf(BusinessRuleViolationException.class);
        verify(repo, never()).save(any());
    }
}
