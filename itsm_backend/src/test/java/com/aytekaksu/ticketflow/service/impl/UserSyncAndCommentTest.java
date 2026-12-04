package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.dto.request.SyncUserRequest;
import com.aytekaksu.ticketflow.entity.Comment;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.ForbiddenException;
import com.aytekaksu.ticketflow.mapper.CommentMapper;
import com.aytekaksu.ticketflow.mapper.UserMapper;
import com.aytekaksu.ticketflow.repository.CommentRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.UserService;
import com.aytekaksu.ticketflow.service.impl.CommentServiceImpl;
import com.aytekaksu.ticketflow.service.impl.UserServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.aytekaksu.ticketflow.support.Fixtures.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class UserSyncAndCommentTest {

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    private void loginAs(String sub, String email, List<String> roles) {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none").subject(sub)
                .claim("preferred_username", "realuser").claim("name", "Real User").claim("email", email)
                .claim("realm_access", Map.of("roles", roles))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @Test void syncIgnoresKeycloakIdFromBody() {
        UserRepository repo = mock(UserRepository.class);
        when(repo.findByKeycloakId(anyString())).thenReturn(Optional.empty());
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        UserServiceImpl service = new UserServiceImpl(repo, mock(UserMapper.class));

        loginAs("attacker-sub", "attacker@test.local", List.of("ITSM_USER"));
        // Attacker tries to overwrite the victim's shadow record with fake data and ADMIN role
        service.syncUserFromKeycloak(new SyncUserRequest("x", "Fake", "fake@test.local", User.Role.ITSM_ADMIN, "victim-sub"));

        verify(repo, never()).findByKeycloakId("victim-sub");
        var captor = ArgumentCaptor.forClass(User.class);
        verify(repo).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getKeycloakId()).isEqualTo("attacker-sub");
        assertThat(saved.getEmail()).isEqualTo("attacker@test.local");
        assertThat(saved.getFullName()).isEqualTo("Real User");
        assertThat(saved.getRole()).isEqualTo(User.Role.ITSM_USER);   // role from token, not body
    }

    @Test void syncWorksWithoutRealmAccessClaim() {
        UserRepository repo = mock(UserRepository.class);
        when(repo.findByKeycloakId(anyString())).thenReturn(Optional.empty());
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        UserServiceImpl service = new UserServiceImpl(repo, mock(UserMapper.class));

        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none").subject("s1")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        assertThatCode(() -> service.syncUserFromKeycloak(
                new SyncUserRequest("u", "Name", "n@test.local", User.Role.ITSM_USER, "s1"))).doesNotThrowAnyException();
    }

    @Test void commentsOfForeignTicketAreForbidden() {
        TicketAccessService access = mock(TicketAccessService.class);
        UserService userService = mock(UserService.class);
        CommentRepository repo = mock(CommentRepository.class);
        CommentServiceImpl service = new CommentServiceImpl(repo, mock(CommentMapper.class), userService, access);
        when(access.getAccessibleTicket("T")).thenThrow(new ForbiddenException());

        assertThatThrownBy(() -> service.getCommentsByTicketUuid("T")).isInstanceOf(ForbiddenException.class);
        verify(repo, never()).findByTicketUuidOrderByCreatedAtDesc(any());
    }

    @Test void deletingSomeoneElsesCommentIsForbidden() {
        UserService userService = mock(UserService.class);
        CommentRepository repo = mock(CommentRepository.class);
        CommentServiceImpl service = new CommentServiceImpl(repo, mock(CommentMapper.class), userService, mock(TicketAccessService.class));
        User author = user(1, User.Role.ITSM_USER);
        User other = user(2, User.Role.ITSM_AGENT);
        Ticket t = ticket("T", author, Ticket.Status.NEW, null);
        Comment c = Comment.builder().id(3L).user(author).ticket(t).content("c").type(Comment.CommentType.EXTERNAL).build();
        when(repo.findById(3L)).thenReturn(Optional.of(c));
        when(userService.getCurrentUser()).thenReturn(other);

        assertThatThrownBy(() -> service.deleteComment(3L)).isInstanceOf(ForbiddenException.class);
        verify(repo, never()).delete(any());
    }
}
