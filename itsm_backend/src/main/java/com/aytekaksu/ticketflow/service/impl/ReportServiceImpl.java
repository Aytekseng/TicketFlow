package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.dto.response.ReportSummaryResponse;
import com.aytekaksu.ticketflow.dto.response.ReportSummaryResponse.AgentStats;
import com.aytekaksu.ticketflow.entity.Ticket.Priority;
import com.aytekaksu.ticketflow.entity.Ticket.Status;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository.ResolutionTimes;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.repository.WorklogRepository;
import com.aytekaksu.ticketflow.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RequiredArgsConstructor
@Service
public class ReportServiceImpl implements ReportService {
    private static final Set<Status> OPEN_STATUSES = EnumSet.of(Status.NEW, Status.IN_PROGRESS, Status.WAITING_FOR_CUSTOMER);
    private static final Set<Status> DONE_STATUSES = EnumSet.of(Status.RESOLVED, Status.CLOSED);

    private final TicketRepository ticketRepository;
    private final WorklogRepository worklogRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public ReportSummaryResponse getSummary() {
        Map<Status, Long> byStatus = new EnumMap<>(Status.class);
        for (Status s : Status.values()) byStatus.put(s, 0L);
        ticketRepository.countByStatus().forEach(c -> byStatus.put(c.getStatus(), c.getCount()));

        Map<Priority, Long> byPriority = new EnumMap<>(Priority.class);
        for (Priority p : Priority.values()) byPriority.put(p, 0L);
        ticketRepository.countByPriority().forEach(c -> byPriority.put(c.getPriority(), c.getCount()));

        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long open = OPEN_STATUSES.stream().mapToLong(byStatus::get).sum();
        long openBreached = ticketRepository.countOverdue(OPEN_STATUSES, LocalDateTime.now());

        List<ResolutionTimes> resolved = ticketRepository.findResolutionTimes();
        Double compliance = null;
        Long averageMinutes = null;
        if (!resolved.isEmpty()) {
            long onTime = resolved.stream().filter(r -> !r.getResolvedAt().isAfter(r.getSlaTargetDate())).count();
            compliance = Math.round(onTime * 1000.0 / resolved.size()) / 10.0;
            averageMinutes = Math.round(resolved.stream()
                    .mapToLong(r -> Duration.between(r.getCreatedAt(), r.getResolvedAt()).toMinutes())
                    .average().orElse(0));
        }

        return new ReportSummaryResponse(total, open, openBreached, byStatus, byPriority,
                resolved.size(), compliance, averageMinutes, buildAgentStats());
    }

    private List<AgentStats> buildAgentStats() {
        Map<Long, long[]> ticketCounts = new HashMap<>(); // [open, resolved]
        ticketRepository.countByAgentAndStatus().forEach(c -> {
            long[] counts = ticketCounts.computeIfAbsent(c.getAgentId(), id -> new long[2]);
            if (OPEN_STATUSES.contains(c.getStatus())) counts[0] += c.getCount();
            else if (DONE_STATUSES.contains(c.getStatus())) counts[1] += c.getCount();
        });

        Map<Long, Long> minutes = new HashMap<>();
        worklogRepository.sumMinutesByAgent().forEach(m -> minutes.put(m.getAgentId(), m.getMinutes()));

        return userRepository.findByRoleOrderByFullNameAsc(User.Role.ITSM_AGENT).stream()
                .map(agent -> {
                    long[] counts = ticketCounts.getOrDefault(agent.getId(), new long[2]);
                    return new AgentStats(agent.getId(), agent.getFullName(), agent.isAvailable(),
                            counts[0], counts[1], minutes.getOrDefault(agent.getId(), 0L));
                })
                .toList();
    }
}
