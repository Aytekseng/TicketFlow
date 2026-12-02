package com.aytekaksu.ticketflow.service;

import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;

/**
 * Single place that decides whether the current user may access a ticket.
 * Standard users (ITSM_USER) may only access tickets they created;
 * staff roles (AGENT, MANAGER, ADMIN) may access all tickets.
 */
public interface TicketAccessService {

    /** Loads the ticket by UUID (404 if missing) and verifies the current user can access it (403 otherwise). */
    Ticket getAccessibleTicket(String uuid);

    /** Verifies the given user can access the given ticket, throws 403 otherwise. */
    void checkAccess(Ticket ticket, User user);

    boolean isStaff(User user);
}
