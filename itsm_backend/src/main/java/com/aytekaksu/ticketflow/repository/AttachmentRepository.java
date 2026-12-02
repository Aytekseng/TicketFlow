package com.aytekaksu.ticketflow.repository;

import com.aytekaksu.ticketflow.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    List<Attachment> findByTicketUuid(String uuid);
}
