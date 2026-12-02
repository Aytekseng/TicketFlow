package com.aytekaksu.ticketflow.repository;

import com.aytekaksu.ticketflow.entity.Worklog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorklogRepository extends JpaRepository<Worklog, Long> {
    List<Worklog> findWorklogsByTicketUuid(String uuid);
}
