package com.aytekaksu.ticketflow.repository;

import com.aytekaksu.ticketflow.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByCreatedByKeycloakId(String keycloakId);
    Optional<Ticket> findByUuid(String uuid);
    boolean existsByUuid(String uuid);
}
