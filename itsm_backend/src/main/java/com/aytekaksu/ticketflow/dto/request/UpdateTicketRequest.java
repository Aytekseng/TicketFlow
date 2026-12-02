package com.aytekaksu.ticketflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.aytekaksu.ticketflow.entity.Ticket.Priority;
import com.aytekaksu.ticketflow.entity.Ticket.Status;

public record UpdateTicketRequest(
    @NotBlank(message = "Başlık boş bırakılamaz!")
    String title,

    @NotNull(message = "Önem derecesi boş bırakılamaz!")
    Priority priority,

    Status status,

    @NotBlank(message = "Açıklama boş bırakılamaz!")
    String description,

    Long assignedToId,

    Long productId
) {}
