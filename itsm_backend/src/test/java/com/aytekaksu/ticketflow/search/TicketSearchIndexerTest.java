package com.aytekaksu.ticketflow.search;

import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.event.TicketEvent;
import com.aytekaksu.ticketflow.event.TicketEventType;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

import static com.aytekaksu.ticketflow.support.Fixtures.ticket;
import static com.aytekaksu.ticketflow.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TicketSearchIndexerTest {

    /** Runs submitted work immediately on the calling thread. */
    static class DirectExecutor extends AbstractExecutorService {
        boolean shutdown;
        @Override public void execute(Runnable command) { command.run(); }
        @Override public void shutdown() { shutdown = true; }
        @Override public List<Runnable> shutdownNow() { shutdown = true; return List.of(); }
        @Override public boolean isShutdown() { return shutdown; }
        @Override public boolean isTerminated() { return shutdown; }
        @Override public boolean awaitTermination(long timeout, TimeUnit unit) { return true; }
    }

    OpenSearchGateway gateway = mock(OpenSearchGateway.class);
    TicketRepository ticketRepository = mock(TicketRepository.class);
    ExecutorService worker = new DirectExecutor();
    TicketSearchIndexer indexer = new TicketSearchIndexer(gateway, ticketRepository, worker);

    User customer = user(1, User.Role.ITSM_USER);
    Ticket current = ticket("uuid-1", customer, Status.IN_PROGRESS, null);

    private TicketEvent event(TicketEventType type) {
        return new TicketEvent(type, "uuid-1", "old title", Ticket.Priority.HIGH, null, Status.NEW, null,
                null, null, null, LocalDateTime.now());
    }

    @Test void ticketEvent_indexesCurrentStateFromDatabase() {
        current.setTitle("new title");
        when(ticketRepository.findByUuidWithOwner("uuid-1")).thenReturn(Optional.of(current));

        indexer.onTicketEvent(event(TicketEventType.UPDATED));

        ArgumentCaptor<TicketSearchDocument> document = ArgumentCaptor.forClass(TicketSearchDocument.class);
        verify(gateway).index(document.capture());
        assertThat(document.getValue().title()).isEqualTo("new title");
        assertThat(document.getValue().status()).isEqualTo("IN_PROGRESS");
        assertThat(document.getValue().ownerKeycloakId()).isEqualTo("kc-1");
    }

    @Test void searchEngineDown_doesNotPropagate() {
        when(ticketRepository.findByUuidWithOwner("uuid-1")).thenReturn(Optional.of(current));
        doThrow(new RuntimeException("connection refused")).when(gateway).index(any());

        assertThatCode(() -> indexer.onTicketEvent(event(TicketEventType.CREATED))).doesNotThrowAnyException();
    }

    @Test void deletedTicket_isSkipped() {
        when(ticketRepository.findByUuidWithOwner("uuid-1")).thenReturn(Optional.empty());

        indexer.onTicketEvent(event(TicketEventType.UPDATED));

        verify(gateway, never()).index(any());
    }

    @Test void startup_createsIndexAndIndexesAllTickets() {
        when(ticketRepository.findAllWithOwner()).thenReturn(List.of(current));

        indexer.onStartup();

        verify(gateway).createIndexIfMissing();
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<TicketSearchDocument>> documents = ArgumentCaptor.forClass(List.class);
        verify(gateway).bulkIndex(documents.capture());
        assertThat(documents.getValue()).extracting(TicketSearchDocument::uuid).containsExactly("uuid-1");
    }

    @Test void startup_searchEngineDown_doesNotStopTheApplication() {
        doThrow(new RuntimeException("connection refused")).when(gateway).createIndexIfMissing();

        assertThatCode(indexer::onStartup).doesNotThrowAnyException();
        verify(gateway, never()).bulkIndex(any());
    }

    @Test void startupFailure_isRepairedByThePeriodicCheck() {
        when(ticketRepository.findAllWithOwner()).thenReturn(List.of(current));
        doThrow(new RuntimeException("connection refused")).doNothing().when(gateway).createIndexIfMissing();

        indexer.onStartup();
        assertThat(indexer.isStale()).isTrue();

        indexer.repairIfStale();
        assertThat(indexer.isStale()).isFalse();
        verify(gateway).bulkIndex(any());
    }

    @Test void healthyIndex_isNotRebuiltByThePeriodicCheck() {
        when(ticketRepository.findAllWithOwner()).thenReturn(List.of(current));
        indexer.onStartup();

        indexer.repairIfStale();

        verify(gateway, times(1)).bulkIndex(any());
    }

    @Test void failedSingleUpdate_marksIndexForRebuild() {
        when(ticketRepository.findAllWithOwner()).thenReturn(List.of(current));
        when(ticketRepository.findByUuidWithOwner("uuid-1")).thenReturn(Optional.of(current));
        indexer.onStartup();
        doThrow(new RuntimeException("timeout")).when(gateway).index(any());

        indexer.onTicketEvent(event(TicketEventType.UPDATED));
        assertThat(indexer.isStale()).isTrue();

        indexer.repairIfStale();
        verify(gateway, times(2)).bulkIndex(any());
        assertThat(indexer.isStale()).isFalse();
    }
}
