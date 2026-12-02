package com.aytekaksu.ticketflow.dto.request;

import com.aytekaksu.ticketflow.entity.Ticket;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateTicketRequest(
        @NotBlank(message = "Başlık boş bırakılamaz!")
        String title,

        @NotNull(message = "Önem derecesi boş bırakılamaz!")
        Ticket.Priority priority,

        @NotBlank(message = "Açıklama boş bırakılamaz!")
        String description,

        Long productId
) {}
