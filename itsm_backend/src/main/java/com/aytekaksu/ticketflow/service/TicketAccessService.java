package com.aytekaksu.ticketflow.service;

import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;

/**
 * Single place that decides whether the current user may access a ticket (ownership check).
 * Standard users may only access tickets they created; support staff (AGENT, MANAGER, ADMIN,
 * read from the JWT) may access all tickets.
 */
public interface TicketAccessService {

    /** Loads the ticket by UUID (404 if missing) and verifies the current user can access it (403 otherwise). */
    Ticket getAccessibleTicket(String uuid);

    /** Verifies the given user can access the given ticket, throws 403 otherwise. */
    void checkAccess(Ticket ticket, User user);

    /** True if the given user created the ticket. */
    boolean isOwner(Ticket ticket, User user);
}
