package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.dto.request.WorklogRequest;
import com.aytekaksu.ticketflow.dto.response.WorklogResponse;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.entity.Worklog;
import com.aytekaksu.ticketflow.exception.BusinessRuleViolationException;
import com.aytekaksu.ticketflow.exception.ErrorCode;
import com.aytekaksu.ticketflow.exception.ResourceNotFoundException;
import com.aytekaksu.ticketflow.exception.ValidationException;
import com.aytekaksu.ticketflow.mapper.WorklogMapper;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.WorklogRepository;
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
    private final TicketRepository ticketRepository;
    private final UserService userService;
    private final WorklogMapper worklogMapper;

    @Override
    public List<WorklogResponse> getWorklogsByTicketUuid(String uuid) {
        if(uuid.isEmpty())
            throw new ValidationException(ErrorCode.VALIDATION_ERROR.getDefaultMessage());

        User currentUser = userService.getCurrentUser();

        if(currentUser.getRole().equals(User.Role.ITSM_USER)){
            log.warn("Unauthorized action. User keycloak Id: {}",currentUser.getKeycloakId());
            throw new BusinessRuleViolationException(ErrorCode.BUSINESS_RULE_VIOLATION.getDefaultMessage());
        }

        return worklogRepository.findWorklogsByTicketUuid(uuid).stream().map(worklogMapper::toResponse).toList();
    }

    @Override
    public WorklogResponse addWorklogToTicket(String uuid,WorklogRequest request) {
        if(request == null){
            throw new ValidationException(ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        }
        User currentUser = userService.getCurrentUser();

        if(currentUser.getRole().equals(User.Role.ITSM_USER)){
            log.warn("Unauthorized action. User keycloak Id: {}",currentUser.getKeycloakId());
            throw new BusinessRuleViolationException(ErrorCode.BUSINESS_RULE_VIOLATION.getDefaultMessage());
        }

        Ticket existingTicket = ticketRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage()));

        Worklog worklog = worklogMapper.toEntity(request);
        worklog.setTicket(existingTicket);
        worklog.setAgent(currentUser);
        existingTicket.getWorklogs().add(worklog);

        Worklog savedWorklog = worklogRepository.save(worklog);
        log.info("Worklog has been added. Id: {}, Added by: {}.", worklog.getId(),currentUser.getFullName());

        return worklogMapper.toResponse(savedWorklog);
    }
}
