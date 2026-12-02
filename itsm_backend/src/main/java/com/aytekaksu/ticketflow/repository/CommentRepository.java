package com.aytekaksu.ticketflow.repository;

import com.aytekaksu.ticketflow.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByTicketUuidOrderByCreatedAtDesc(String uuid);
}
