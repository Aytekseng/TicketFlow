package com.aytekaksu.ticketflow.search;

import com.aytekaksu.ticketflow.dto.response.TicketResponse;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.ValidationException;
import com.aytekaksu.ticketflow.mapper.TicketMapper;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.aytekaksu.ticketflow.support.Fixtures.loginWithRoles;
import static com.aytekaksu.ticketflow.support.Fixtures.logout;
import static com.aytekaksu.ticketflow.support.Fixtures.ticket;
import static com.aytekaksu.ticketflow.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TicketSearchServiceTest {

    OpenSearchGateway gateway = mock(OpenSearchGateway.class);
    TicketRepository ticketRepository = mock(TicketRepository.class);
    TicketMapper ticketMapper = mock(TicketMapper.class);
    TicketSearchService service = new TicketSearchService(gateway, ticketRepository, ticketMapper);

    User customer = user(1, User.Role.ITSM_USER);
    User other = user(2, User.Role.ITSM_USER);
    Ticket mine = ticket("aaaa-1", customer, Status.NEW, null);
    Ticket alsoMine = ticket("bbbb-2", customer, Status.NEW, null);
    Ticket notMine = ticket("cccc-3", other, Status.NEW, null);

    @BeforeEach void setUp() {
        when(ticketMapper.toResponse(any())).thenAnswer(i -> new TicketResponse(i.getArgument(0, Ticket.class).getUuid(),
                null, null, null, null, null, null, null, null, false, null, null, null));
    }

    @AfterEach void tearDown() { logout(); }

    private static List<String> uuids(List<TicketResponse> responses) {
        return responses.stream().map(TicketResponse::uuid).toList();
    }

    @Test void tooShortQuery_isRejected() {
        loginWithRoles("kc-1", "ITSM_USER");

        assertThatThrownBy(() -> service.search(" a ")).isInstanceOf(ValidationException.class);
        verifyNoInteractions(gateway);
    }

    @Test void staff_searchesAllTickets_inSearchEngineOrder() {
        loginWithRoles("kc-9", "ITSM_AGENT");
        when(gateway.search(eq("yazıcı"), isNull(), anyInt())).thenReturn(List.of("cccc-3", "aaaa-1"));
        when(ticketRepository.findByUuidInWithOwner(any())).thenReturn(List.of(mine, notMine));

        assertThat(uuids(service.search("  yazıcı "))).containsExactly("cccc-3", "aaaa-1");
    }

    @Test void customer_searchIsLimitedToOwnTickets() {
        loginWithRoles("kc-1", "ITSM_USER");
        when(gateway.search("yazıcı", "kc-1", TicketSearchService.MAX_RESULTS)).thenReturn(List.of("aaaa-1"));
        when(ticketRepository.findByUuidInWithOwner(any())).thenReturn(List.of(mine));

        assertThat(uuids(service.search("yazıcı"))).containsExactly("aaaa-1");
        verify(gateway).search("yazıcı", "kc-1", TicketSearchService.MAX_RESULTS);
    }

    @Test void customer_neverSeesSomeoneElsesTicket_evenIfIndexIsWrong() {
        loginWithRoles("kc-1", "ITSM_USER");
        when(gateway.search(anyString(), eq("kc-1"), anyInt())).thenReturn(List.of("cccc-3", "aaaa-1"));
        when(ticketRepository.findByUuidInWithOwner(any())).thenReturn(List.of(notMine, mine));

        assertThat(uuids(service.search("yazıcı"))).containsExactly("aaaa-1");
    }

    @Test void noHits_doesNotQueryDatabase() {
        loginWithRoles("kc-9", "ITSM_MANAGER");
        when(gateway.search(anyString(), isNull(), anyInt())).thenReturn(List.of());

        assertThat(service.search("yok")).isEmpty();
        verifyNoInteractions(ticketRepository);
    }

    @Test void searchEngineDown_staffFallsBackToDatabase() {
        loginWithRoles("kc-9", "ITSM_ADMIN");
        when(gateway.search(anyString(), any(), anyInt())).thenThrow(new RuntimeException("connection refused"));
        when(ticketRepository.searchByText(eq("%9dc145ae%"), any())).thenReturn(List.of(mine));

        assertThat(uuids(service.search("#9DC145AE"))).containsExactly("aaaa-1");
    }

    @Test void searchEngineDown_customerFallbackIsStillLimitedToOwnTickets() {
        loginWithRoles("kc-1", "ITSM_USER");
        when(gateway.search(anyString(), any(), anyInt())).thenThrow(new RuntimeException("timeout"));
        when(ticketRepository.searchByTextForOwner(eq("%yazıcı%"), eq("kc-1"), any())).thenReturn(List.of(mine, alsoMine));

        assertThat(uuids(service.search("Yazıcı"))).containsExactly("aaaa-1", "bbbb-2");
    }

    @Test void databaseFallback_ignoresLikeWildcardsTypedByUser() {
        loginWithRoles("kc-9", "ITSM_AGENT");
        when(gateway.search(anyString(), any(), anyInt())).thenThrow(new RuntimeException("down"));

        service.search("%_%ab");

        verify(ticketRepository).searchByText(eq("%ab%"), any());
    }
}
