package com.aytekaksu.ticketflow.dto.response;

public record AttachmentDownloadResponse(
    byte[] data,
    String fileName,
    String fileType
) {
}
