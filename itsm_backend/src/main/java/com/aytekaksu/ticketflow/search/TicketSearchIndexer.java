package com.aytekaksu.ticketflow.search;

import com.aytekaksu.ticketflow.event.TicketEvent;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import jakarta.annotation.PreDestroy;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Keeps the search index in sync with the database (REQ-FUNC-007).
 * On startup all tickets are (re)indexed; afterwards every ticket event re-indexes that ticket
 * with its current state from the database. Work runs on a single background thread, so updates
 * of one ticket are applied in order and requests never wait for OpenSearch.
 * If OpenSearch is down the failure is only logged; search falls back to the database and the
 * index catches up on the next change or restart.
 */
@Log4j2
@Component
public class TicketSearchIndexer {

    private final OpenSearchGateway gateway;
    private final TicketRepository ticketRepository;
    private final ExecutorService worker;

    @Autowired
    public TicketSearchIndexer(OpenSearchGateway gateway, TicketRepository ticketRepository) {
        this(gateway, ticketRepository, Executors.newSingleThreadExecutor(r -> new Thread(r, "search-indexer")));
    }

    TicketSearchIndexer(OpenSearchGateway gateway, TicketRepository ticketRepository, ExecutorService worker) {
        this.gateway = gateway;
        this.ticketRepository = ticketRepository;
        this.worker = worker;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        worker.execute(this::reindexAll);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTicketEvent(TicketEvent event) {
        worker.execute(() -> reindex(event.ticketUuid()));
    }

    void reindexAll() {
        try {
            gateway.createIndexIfMissing();
            var documents = ticketRepository.findAllWithOwner().stream().map(TicketSearchDocument::of).toList();
            gateway.bulkIndex(documents);
            log.info("Search index is up to date. Tickets indexed: {}", documents.size());
        } catch (RuntimeException ex) {
            log.warn("Search index could not be built; search will use the database. Reason: {}", ex.getMessage());
        }
    }

    void reindex(String uuid) {
        try {
            ticketRepository.findByUuidWithOwner(uuid)
                    .ifPresent(ticket -> gateway.index(TicketSearchDocument.of(ticket)));
        } catch (RuntimeException ex) {
            log.warn("Ticket could not be indexed. Ticket: {}, Reason: {}", uuid, ex.getMessage());
        }
    }

    @PreDestroy
    void shutdown() {
        worker.shutdown();
    }
}
