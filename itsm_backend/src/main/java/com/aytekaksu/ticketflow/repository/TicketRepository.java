package com.aytekaksu.ticketflow.repository;

import com.aytekaksu.ticketflow.entity.Ticket;
import org.springframework.data.domain.Pageable;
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

    // --- Search ---

    @Query("select t from Ticket t join fetch t.createdBy")
    List<Ticket> findAllWithOwner();

    @Query("select t from Ticket t join fetch t.createdBy where t.uuid = :uuid")
    Optional<Ticket> findByUuidWithOwner(@Param("uuid") String uuid);

    @Query("select t from Ticket t join fetch t.createdBy where t.uuid in :uuids")
    List<Ticket> findByUuidInWithOwner(@Param("uuids") Collection<String> uuids);

    /** Database fallback for search: pattern is lower-case and wrapped in %. */
    @Query("select t from Ticket t join fetch t.createdBy " +
           "where lower(t.title) like :pattern or lower(t.description) like :pattern or t.uuid like :pattern " +
           "order by t.createdAt desc")
    List<Ticket> searchByText(@Param("pattern") String pattern, Pageable pageable);

    @Query("select t from Ticket t join fetch t.createdBy " +
           "where t.createdBy.keycloakId = :ownerId " +
           "and (lower(t.title) like :pattern or lower(t.description) like :pattern or t.uuid like :pattern) " +
           "order by t.createdAt desc")
    List<Ticket> searchByTextForOwner(@Param("pattern") String pattern, @Param("ownerId") String ownerId, Pageable pageable);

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
