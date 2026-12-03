package com.aytekaksu.ticketflow.dto.response;

import com.aytekaksu.ticketflow.entity.Comment;

import java.time.LocalDateTime;

public record CommentResponse(
   Long id,
   String content,
   Comment.CommentType type,
   String fullName,
   String role,
   LocalDateTime createdAt,
   Long userId
) {}
