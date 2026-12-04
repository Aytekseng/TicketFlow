package com.aytekaksu.ticketflow.event;

import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.Ticket.Priority;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;

import java.time.LocalDateTime;

/**
 * Something that happened to a ticket. Published by TicketServiceImpl and handled after the
 * transaction commits (Kafka audit log, e-mail notifications).
 * It is a snapshot: listeners run after the persistence session is closed, so everything they
 * need is copied here instead of being loaded lazily from the entity.
 */
public record TicketEvent(
        TicketEventType type,
        String ticketUuid,
        String title,
        Priority priority,
        Status previousStatus,
        Status status,
        LocalDateTime slaTargetDate,
        Person actor,
        Person owner,
        Person assignee,
        LocalDateTime occurredAt
) {
    public record Person(Long id, String username, String fullName, String email) {
        static Person of(User user) {
            return user == null ? null : new Person(user.getId(), user.getUsername(), user.getFullName(), user.getEmail());
        }
    }

    public static TicketEvent of(TicketEventType type, Ticket ticket, Status previousStatus, User actor) {
        return new TicketEvent(type, ticket.getUuid(), ticket.getTitle(), ticket.getPriority(), previousStatus,
                ticket.getStatus(), ticket.getSlaTargetDate(), Person.of(actor), Person.of(ticket.getCreatedBy()),
                Person.of(ticket.getAssignedTo()), LocalDateTime.now());
    }
}
