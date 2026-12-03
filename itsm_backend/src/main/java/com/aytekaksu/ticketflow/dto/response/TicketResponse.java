package com.aytekaksu.ticketflow.dto.response;

import com.aytekaksu.ticketflow.entity.Ticket.Priority;
import com.aytekaksu.ticketflow.entity.Ticket.Status;

import java.time.LocalDateTime;

public record TicketResponse (
    String uuid,
    String title,
    Priority priority,
    Status status,
    String description,
    UserSummaryResponse assignedTo,
    Long productId,
    ProductSummaryResponse product,
    LocalDateTime slaTargetDate,
    boolean slaBreached,
    LocalDateTime resolvedAt,
    LocalDateTime createdAt,
    UserSummaryResponse createdBy
) {}
