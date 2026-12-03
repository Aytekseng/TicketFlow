package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.config.SecurityUtilsConfig;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.ForbiddenException;
import com.aytekaksu.ticketflow.exception.ResourceNotFoundException;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

@Log4j2
@RequiredArgsConstructor
@Service
public class TicketAccessServiceImpl implements TicketAccessService {
    private final TicketRepository ticketRepository;
    private final UserService userService;

    @Override
    public Ticket getAccessibleTicket(String uuid) {
        Ticket ticket = ticketRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Bilet bulunamadı! ID: " + uuid));
        checkAccess(ticket, userService.getCurrentUser());
        return ticket;
    }

    @Override
    public void checkAccess(Ticket ticket, User user) {
        if (SecurityUtilsConfig.isStaff())
            return;

        if (!isOwner(ticket, user)) {
            log.warn("Unauthorized ticket access attempt. User ID: {}, Ticket UUID: {}", user.getId(), ticket.getUuid());
            throw new ForbiddenException("Bu bilete erişim yetkiniz yok!");
        }
    }

    @Override
    public boolean isOwner(Ticket ticket, User user) {
        return ticket.getCreatedBy() != null && ticket.getCreatedBy().getId().equals(user.getId());
    }
}
