package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.dto.request.WorklogRequest;
import com.aytekaksu.ticketflow.dto.response.WorklogResponse;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.entity.Worklog;
import com.aytekaksu.ticketflow.exception.ErrorCode;
import com.aytekaksu.ticketflow.exception.ForbiddenException;
import com.aytekaksu.ticketflow.exception.ValidationException;
import com.aytekaksu.ticketflow.mapper.WorklogMapper;
import com.aytekaksu.ticketflow.repository.WorklogRepository;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.UserService;
import com.aytekaksu.ticketflow.service.WorklogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

import java.util.List;


@Log4j2
@RequiredArgsConstructor
@Service
public class WorklogServiceImpl implements WorklogService {
    private final WorklogRepository worklogRepository;
    private final UserService userService;
    private final TicketAccessService ticketAccessService;
    private final WorklogMapper worklogMapper;

    @Override
    public List<WorklogResponse> getWorklogsByTicketUuid(String uuid) {
        if(uuid.isEmpty())
            throw new ValidationException(ErrorCode.VALIDATION_ERROR.getDefaultMessage());

        User currentUser = userService.getCurrentUser();
        requireStaff(currentUser);
        ticketAccessService.getAccessibleTicket(uuid);

        return worklogRepository.findWorklogsByTicketUuid(uuid).stream().map(worklogMapper::toResponse).toList();
    }

    @Override
    public WorklogResponse addWorklogToTicket(String uuid,WorklogRequest request) {
        if(request == null){
            throw new ValidationException(ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        }
        User currentUser = userService.getCurrentUser();
        requireStaff(currentUser);

        Ticket existingTicket = ticketAccessService.getAccessibleTicket(uuid);

        Worklog worklog = worklogMapper.toEntity(request);
        worklog.setTicket(existingTicket);
        worklog.setAgent(currentUser);
        existingTicket.getWorklogs().add(worklog);

        Worklog savedWorklog = worklogRepository.save(worklog);
        log.info("Worklog has been added. Id: {}, Added by: {}.", worklog.getId(),currentUser.getFullName());

        return worklogMapper.toResponse(savedWorklog);
    }

    private void requireStaff(User user){
        if(!ticketAccessService.isStaff(user)){
            log.warn("Unauthorized worklog action. User keycloak Id: {}", user.getKeycloakId());
            throw new ForbiddenException("Efor kayıtlarına sadece destek personeli erişebilir.");
        }
    }
}
