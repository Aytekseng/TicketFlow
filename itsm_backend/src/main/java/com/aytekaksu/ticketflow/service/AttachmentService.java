package com.aytekaksu.ticketflow.service;

import com.aytekaksu.ticketflow.dto.response.AttachmentDownloadResponse;
import com.aytekaksu.ticketflow.dto.response.AttachmentResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface AttachmentService {
    List<AttachmentResponse> getAttachmentsByTicketUuid(String uuid);
    AttachmentResponse uploadAttachment(String uuid, MultipartFile file);
    AttachmentDownloadResponse downloadAttachment(Long attachmentId);
    void deleteAttachment(Long attachmentId);
}
