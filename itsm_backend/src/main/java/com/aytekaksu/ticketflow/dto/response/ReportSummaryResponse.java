package com.aytekaksu.ticketflow.dto.response;

import com.aytekaksu.ticketflow.entity.Ticket;

import java.util.List;
import java.util.Map;

/**
 * Management overview of all tickets.
 * slaCompliancePercent and averageResolutionMinutes are null while no ticket has a recorded resolution time.
 */
public record ReportSummaryResponse(
    long totalTickets,
    long openTickets,
    long openSlaBreached,
    Map<Ticket.Status, Long> byStatus,
    Map<Ticket.Priority, Long> byPriority,
    long resolvedWithTimestamp,
    Double slaCompliancePercent,
    Long averageResolutionMinutes,
    List<AgentStats> agents
) {
    public record AgentStats(
        Long id,
        String fullName,
        boolean available,
        long openTickets,
        long resolvedTickets,
        long worklogMinutes
    ) {}
}
