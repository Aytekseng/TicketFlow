package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.dto.request.CommentRequest;
import com.aytekaksu.ticketflow.dto.response.CommentResponse;
import com.aytekaksu.ticketflow.entity.Comment;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.BusinessRuleViolationException;
import com.aytekaksu.ticketflow.exception.ErrorCode;
import com.aytekaksu.ticketflow.exception.ResourceNotFoundException;
import com.aytekaksu.ticketflow.exception.ValidationException;
import com.aytekaksu.ticketflow.mapper.CommentMapper;
import com.aytekaksu.ticketflow.repository.CommentRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.service.CommentService;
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
    private final TicketRepository ticketRepository;
    private final CommentMapper commentMapper;
    private final UserService userService;


    @Override
    @Transactional(readOnly = true)
    public List<CommentResponse> getCommentsByTicketUuid(String uuid) {
        User currentUser = userService.getCurrentUser();
        var allComments = commentRepository.findByTicketUuidOrderByCreatedAtDesc(uuid);
        if(currentUser.getRole() == User.Role.ITSM_USER){
            return allComments.stream()
                    .filter(comment -> comment.getType() == Comment.CommentType.EXTERNAL)
                    .map(commentMapper::toResponse)
                    .toList();
        }

        return allComments.stream()
                .map(commentMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CommentResponse addCommentToTicket(String uuid, CommentRequest request) {
        if(request == null) {
            throw new ValidationException(ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        }

        Ticket ticket = ticketRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage()));

        User currentUser = userService.getCurrentUser();

        Comment.CommentType type = Comment.CommentType.EXTERNAL;
        if(currentUser.getRole() == User.Role.ITSM_USER || request.isInternal()){
            type = Comment.CommentType.INTERNAL;
        }

        Comment comment = new Comment();
        comment.setContent(request.content());
        comment.setType(type);
        comment.setTicket(ticket);
        comment.setUser(currentUser);

        Comment savedComment = commentRepository.save(comment);
        log.info("Ticket comment has been saved.");

        return commentMapper.toResponse(savedComment);
    }

    @Override
    public void deleteComment(Long commentId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment could not be found!"));
        User currentUser = userService.getCurrentUser();

        boolean isAdmin = currentUser.getRole() == User.Role.ITSM_ADMIN;
        boolean isOwner = comment.getUser().getId().equals(currentUser.getId());

        if (!isAdmin && !isOwner) {
            log.warn("UNAUTHORIZED DELETING ACTION: User {} (ID: {}), Comment ID: {} tried to delete!",
                    currentUser.getFullName(), currentUser.getId(), commentId);
            throw new BusinessRuleViolationException("You can delete comment is your comment or you're admin!");
        }
        log.info("Comment Deleted: User {} (ID: {}), Ticket #{} üzerindeki Yorum #{} değerini sildi.",
                currentUser.getFullName(), currentUser.getId(), comment.getTicket().getId(), commentId);
        commentRepository.delete(comment);
    }
}
