package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.controller.AttachmentController;
import com.aytekaksu.ticketflow.controller.ProductController;
import com.aytekaksu.ticketflow.controller.TicketController;
import com.aytekaksu.ticketflow.dto.request.CommentRequest;
import com.aytekaksu.ticketflow.dto.request.ProductRequest;
import com.aytekaksu.ticketflow.entity.Comment;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.mapper.CommentMapper;
import com.aytekaksu.ticketflow.repository.CommentRepository;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.UserService;
import com.aytekaksu.ticketflow.service.impl.CommentServiceImpl;
import jakarta.validation.Valid;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static com.aytekaksu.ticketflow.support.Fixtures.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CommentAndRoleRulesTest {
    CommentRepository repo = mock(CommentRepository.class);
    UserService userService = mock(UserService.class);
    TicketAccessService access = mock(TicketAccessService.class);
    CommentMapper mapper = mock(CommentMapper.class);
    CommentServiceImpl service;

    User customer = user(1, User.Role.ITSM_USER);
    User agent = user(10, User.Role.ITSM_AGENT);
    Ticket ticket = ticket("T", customer, Ticket.Status.IN_PROGRESS, agent);

    @BeforeEach void setUp() {
        service = new CommentServiceImpl(repo, mapper, userService, access);
        when(access.getAccessibleTicket("T")).thenReturn(ticket);
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @AfterEach void clear() { logout(); }

    private Comment.CommentType savedType() {
        var captor = ArgumentCaptor.forClass(Comment.class);
        verify(repo).save(captor.capture());
        return captor.getValue().getType();
    }

    // ---- madde 6: comment type ----
    @Test void userCommentIsExternal_evenIfInternalRequested() {
        loginWithRoles("kc-1", "ITSM_USER");
        when(userService.getCurrentUser()).thenReturn(customer);
        service.addCommentToTicket("T", new CommentRequest("hello", true));
        assertThat(savedType()).isEqualTo(Comment.CommentType.EXTERNAL);
    }

    @Test void staffCanWriteInternalNote() {
        loginWithRoles("kc-10", "ITSM_AGENT");
        when(userService.getCurrentUser()).thenReturn(agent);
        service.addCommentToTicket("T", new CommentRequest("note", true));
        assertThat(savedType()).isEqualTo(Comment.CommentType.INTERNAL);
    }

    @Test void missingIsInternalFlagDefaultsToExternal() {
        loginWithRoles("kc-10", "ITSM_AGENT");
        when(userService.getCurrentUser()).thenReturn(agent);
        service.addCommentToTicket("T", new CommentRequest("reply", null));   // used to throw NullPointerException
        assertThat(savedType()).isEqualTo(Comment.CommentType.EXTERNAL);
    }

    @Test void userSeesOwnExternalCommentsButNotInternalNotes() {
        Comment ext = Comment.builder().id(1L).type(Comment.CommentType.EXTERNAL).build();
        Comment internal = Comment.builder().id(2L).type(Comment.CommentType.INTERNAL).build();
        when(repo.findByTicketUuidOrderByCreatedAtDesc("T")).thenReturn(List.of(ext, internal));

        loginWithRoles("kc-1", "ITSM_USER");
        service.getCommentsByTicketUuid("T");
        verify(mapper).toResponse(ext);
        verify(mapper, never()).toResponse(internal);

        loginWithRoles("kc-10", "ITSM_AGENT");
        service.getCommentsByTicketUuid("T");
        verify(mapper).toResponse(internal);
    }

    // ---- madde 0 & 9: endpoint role rules live in @PreAuthorize ----
    private static String roles(Class<?> c, String method) {
        Method m = Arrays.stream(c.getDeclaredMethods()).filter(x -> x.getName().equals(method)).findFirst().orElseThrow();
        return m.getAnnotation(PreAuthorize.class).value();
    }

    @Test void endpointRoleRules() {
        assertThat(roles(TicketController.class, "claimTicket")).isEqualTo("hasRole('ITSM_AGENT')");
        assertThat(roles(TicketController.class, "assignTicket")).isEqualTo("hasRole('ITSM_MANAGER')");
        assertThat(roles(TicketController.class, "cancelTicket")).contains("ITSM_USER");
        assertThat(roles(AttachmentController.class, "delete")).isEqualTo("hasRole('ITSM_ADMIN')");
        assertThat(roles(AttachmentController.class, "upload")).contains("ITSM_USER", "ITSM_AGENT");
        assertThat(roles(ProductController.class, "delete")).isEqualTo("hasRole('ITSM_ADMIN')");
        assertThat(roles(ProductController.class, "getAll")).contains("ITSM_AGENT", "ITSM_MANAGER");
        assertThat(roles(ProductController.class, "getProductById")).contains("ITSM_AGENT", "ITSM_MANAGER");
    }

    @Test void everyControllerEndpointHasRoleRule() {
        for (Class<?> c : List.of(TicketController.class, ProductController.class, AttachmentController.class)) {
            Arrays.stream(c.getDeclaredMethods())
                    .filter(m -> java.lang.reflect.Modifier.isPublic(m.getModifiers()))
                    .forEach(m -> assertThat(m.getAnnotation(PreAuthorize.class))
                            .as(c.getSimpleName() + "." + m.getName()).isNotNull());
        }
    }

    @Test void productWriteEndpointsValidateBody() throws Exception {
        for (String name : new String[]{"create", "update"}) {
            Method m = Arrays.stream(ProductController.class.getDeclaredMethods())
                    .filter(x -> x.getName().equals(name)).findFirst().orElseThrow();
            int idx = Arrays.asList(m.getParameterTypes()).indexOf(ProductRequest.class);
            assertThat(Arrays.stream(m.getParameterAnnotations()[idx]).anyMatch(a -> a instanceof Valid)).as(name).isTrue();
        }
    }
}
