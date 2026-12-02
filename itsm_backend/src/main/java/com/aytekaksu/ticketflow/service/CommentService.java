package com.aytekaksu.ticketflow.service;

import com.aytekaksu.ticketflow.dto.request.CommentRequest;
import com.aytekaksu.ticketflow.dto.response.CommentResponse;

import java.util.List;

public interface CommentService {
    List<CommentResponse> getCommentsByTicketUuid(String uuid);
    CommentResponse addCommentToTicket(String uuid, CommentRequest request);
    void deleteComment(Long commentId);
}
