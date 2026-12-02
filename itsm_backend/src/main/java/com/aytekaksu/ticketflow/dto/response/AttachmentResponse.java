package com.aytekaksu.ticketflow.dto.response;

import java.time.LocalDateTime;

public record AttachmentResponse (
    Long id,
    String ticketUuid,
    String fileName,
    String fileType,
    Long fileSize,
    LocalDateTime createdAt
) {}
