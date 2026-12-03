package com.aytekaksu.ticketflow.service;

import com.aytekaksu.ticketflow.dto.request.CreateTicketRequest;
import com.aytekaksu.ticketflow.dto.request.UpdateTicketRequest;
import com.aytekaksu.ticketflow.dto.response.TicketResponse;

import java.util.List;

public interface TicketService {
    List<TicketResponse> getAllTickets();
    TicketResponse getTicketByUuid(String uuid);
    TicketResponse createTicket(CreateTicketRequest request);
    TicketResponse updateTicket(String uuid, UpdateTicketRequest request);
    TicketResponse assignTicket(String uuid, Long agentId);
    TicketResponse claimTicket(String uuid);
    TicketResponse cancelTicket(String uuid);
}
