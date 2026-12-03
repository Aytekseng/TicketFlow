package com.aytekaksu.ticketflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import com.aytekaksu.ticketflow.entity.Ticket.Priority;
import com.aytekaksu.ticketflow.entity.Ticket.Status;

/**
 * Full ticket form. Priority and status are optional (null keeps the current value) and are
 * applied for support staff only. A null productId removes the linked product.
 */
public record UpdateTicketRequest(
    @NotBlank(message = "Başlık boş bırakılamaz!")
    String title,

    Priority priority,

    Status status,

    @NotBlank(message = "Açıklama boş bırakılamaz!")
    String description,

    Long assignedToId,

    Long productId
) {}
