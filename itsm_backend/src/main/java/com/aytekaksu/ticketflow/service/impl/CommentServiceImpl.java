package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.config.SecurityUtilsConfig;
import com.aytekaksu.ticketflow.dto.request.CommentRequest;
import com.aytekaksu.ticketflow.dto.response.CommentResponse;
import com.aytekaksu.ticketflow.entity.Comment;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.BusinessRuleViolationException;
import com.aytekaksu.ticketflow.exception.ErrorCode;
import com.aytekaksu.ticketflow.exception.ForbiddenException;
import com.aytekaksu.ticketflow.exception.ResourceNotFoundException;
import com.aytekaksu.ticketflow.exception.ValidationException;
import com.aytekaksu.ticketflow.mapper.CommentMapper;
import com.aytekaksu.ticketflow.repository.CommentRepository;
import com.aytekaksu.ticketflow.service.CommentService;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Log4j2
@RequiredArgsConstructor
@Service
public class CommentServiceImpl implements CommentService {
    private final CommentRepository commentRepository;
    private final CommentMapper commentMapper;
    private final UserService userService;
    private final TicketAccessService ticketAccessService;

    @Override
    @Transactional(readOnly = true)
    public List<CommentResponse> getCommentsByTicketUuid(String uuid) {
        ticketAccessService.getAccessibleTicket(uuid);
        var allComments = commentRepository.findByTicketUuidOrderByCreatedAtDesc(uuid);

        // Internal notes are visible to support staff only
        boolean staff = SecurityUtilsConfig.isStaff();
        return allComments.stream()
                .filter(comment -> staff || comment.getType() == Comment.CommentType.EXTERNAL)
                .map(commentMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CommentResponse addCommentToTicket(String uuid, CommentRequest request) {
        if(request == null) {
            throw new ValidationException(ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        }

        Ticket ticket = ticketAccessService.getAccessibleTicket(uuid);
        User currentUser = userService.getCurrentUser();

        if(ticket.isFinalStatus())
            throw new BusinessRuleViolationException("Kapalı veya iptal edilmiş bir bilete yorum eklenemez! Bilet ID: " + uuid);

        // Standard users always write external (customer-visible) comments.
        // Only support staff can mark a comment as an internal note.
        boolean internal = SecurityUtilsConfig.isStaff() && Boolean.TRUE.equals(request.isInternal());
        Comment.CommentType type = internal ? Comment.CommentType.INTERNAL : Comment.CommentType.EXTERNAL;

        Comment comment = new Comment();
        comment.setContent(request.content());
        comment.setType(type);
        comment.setTicket(ticket);
        comment.setUser(currentUser);

        Comment savedComment = commentRepository.save(comment);
        log.info("Ticket comment has been saved. Ticket UUID: {}, Type: {}", uuid, type);

        return commentMapper.toResponse(savedComment);
    }

    @Override
    public void deleteComment(Long commentId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Yorum bulunamadı!"));
        User currentUser = userService.getCurrentUser();

        boolean isAdmin = SecurityUtilsConfig.isAdmin();
        boolean isOwner = comment.getUser().getId().equals(currentUser.getId());

        if (!isAdmin && !isOwner) {
            log.warn("Unauthorized comment delete attempt. User ID: {}, Comment ID: {}", currentUser.getId(), commentId);
            throw new ForbiddenException("Sadece kendi yorumunuzu silebilirsiniz (Admin tüm yorumları silebilir).");
        }
        log.info("Comment deleted. User ID: {}, Ticket ID: {}, Comment ID: {}",
                currentUser.getId(), comment.getTicket().getId(), commentId);
        commentRepository.delete(comment);
    }
}
