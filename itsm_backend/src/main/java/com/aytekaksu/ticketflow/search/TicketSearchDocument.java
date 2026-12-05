package com.aytekaksu.ticketflow.search;

import com.aytekaksu.ticketflow.entity.Ticket;

import java.time.LocalDateTime;

/** The part of a ticket that is stored in the search index. */
public record TicketSearchDocument(String uuid, String title, String description, String status, String priority,
                                   String ownerKeycloakId, LocalDateTime createdAt) {

    public static TicketSearchDocument of(Ticket ticket) {
        return new TicketSearchDocument(ticket.getUuid(), ticket.getTitle(), ticket.getDescription(),
                ticket.getStatus().name(), ticket.getPriority().name(),
                ticket.getCreatedBy().getKeycloakId(), ticket.getCreatedAt());
    }
}
