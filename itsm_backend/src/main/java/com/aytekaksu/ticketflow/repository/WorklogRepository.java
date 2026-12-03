package com.aytekaksu.ticketflow.repository;

import com.aytekaksu.ticketflow.entity.Worklog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface WorklogRepository extends JpaRepository<Worklog, Long> {
    List<Worklog> findWorklogsByTicketUuid(String uuid);

    interface AgentMinutes {
        Long getAgentId();
        long getMinutes();
    }

    @Query("select w.agent.id as agentId, sum(w.timeSpent) as minutes from Worklog w group by w.agent.id")
    List<AgentMinutes> sumMinutesByAgent();
}
