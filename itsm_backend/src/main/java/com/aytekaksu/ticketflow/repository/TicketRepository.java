package com.aytekaksu.ticketflow.repository;

import com.aytekaksu.ticketflow.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByCreatedByKeycloakId(String keycloakId);
    Optional<Ticket> findByUuid(String uuid);
    boolean existsByUuid(String uuid);

    /** Open tickets past their SLA target that have not been reported yet (with assignee and owner loaded). */
    @Query("select t from Ticket t left join fetch t.assignedTo join fetch t.createdBy " +
           "where t.status in :statuses and t.slaTargetDate < :now and t.slaBreachNotifiedAt is null " +
           "order by t.slaTargetDate")
    List<Ticket> findUnnotifiedSlaBreaches(@Param("statuses") Collection<Ticket.Status> statuses,
                                           @Param("now") LocalDateTime now);

    // --- Report queries ---

    interface StatusCount {
        Ticket.Status getStatus();
        long getCount();
    }

    interface PriorityCount {
        Ticket.Priority getPriority();
        long getCount();
    }

    interface AgentStatusCount {
        Long getAgentId();
        Ticket.Status getStatus();
        long getCount();
    }

    interface ResolutionTimes {
        LocalDateTime getCreatedAt();
        LocalDateTime getResolvedAt();
        LocalDateTime getSlaTargetDate();
    }

    @Query("select t.status as status, count(t) as count from Ticket t group by t.status")
    List<StatusCount> countByStatus();

    @Query("select t.priority as priority, count(t) as count from Ticket t group by t.priority")
    List<PriorityCount> countByPriority();

    @Query("select count(t) from Ticket t where t.status in :statuses and t.slaTargetDate < :now")
    long countOverdue(@Param("statuses") Collection<Ticket.Status> statuses, @Param("now") LocalDateTime now);

    @Query("select t.assignedTo.id as agentId, t.status as status, count(t) as count " +
           "from Ticket t where t.assignedTo is not null group by t.assignedTo.id, t.status")
    List<AgentStatusCount> countByAgentAndStatus();

    /** Tickets with a recorded resolution time (resolved after V5). */
    @Query("select t.createdAt as createdAt, t.resolvedAt as resolvedAt, t.slaTargetDate as slaTargetDate " +
           "from Ticket t where t.resolvedAt is not null and t.status <> com.aytekaksu.ticketflow.entity.Ticket.Status.CANCELLED")
    List<ResolutionTimes> findResolutionTimes();
}
