package com.aytekaksu.ticketflow.dto.response;

import java.time.LocalDateTime;

public record WorklogResponse(
        Long id,
        Long timeSpent,
        String description,
        LocalDateTime createdAt,
        String agentName,
        Long agentId
) {}
