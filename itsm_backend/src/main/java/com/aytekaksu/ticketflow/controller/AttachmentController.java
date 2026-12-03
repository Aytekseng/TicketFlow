package com.aytekaksu.ticketflow.controller;

import com.aytekaksu.ticketflow.dto.response.ApiResponse;
import com.aytekaksu.ticketflow.dto.response.AttachmentResponse;
import com.aytekaksu.ticketflow.service.AttachmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/attachments")
public class AttachmentController {
    private final AttachmentService attachmentService;

    @PreAuthorize("hasAnyRole('ITSM_USER','ITSM_AGENT','ITSM_MANAGER','ITSM_ADMIN')")
    @GetMapping("/ticket/{ticketUuid}")
    public ResponseEntity<ApiResponse<List<AttachmentResponse>>> getByTicket(@PathVariable String ticketUuid){
        return ResponseEntity.ok(ApiResponse.success(attachmentService.getAttachmentsByTicketUuid(ticketUuid),"Ek dosyalar başarıyla listelendi!"));
    }

    @PreAuthorize("hasAnyRole('ITSM_USER','ITSM_AGENT','ITSM_MANAGER','ITSM_ADMIN')")
    @PostMapping(value = "/ticket/{ticketUuid}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AttachmentResponse>> upload(@PathVariable String ticketUuid, @RequestParam("file")MultipartFile file){
        return new ResponseEntity<>(ApiResponse.success(attachmentService.uploadAttachment(ticketUuid,file),"Dosya başarıyla yüklendi!"), HttpStatus.OK);
    }

    @PreAuthorize("hasAnyRole('ITSM_USER','ITSM_AGENT','ITSM_MANAGER','ITSM_ADMIN')")
    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long attachmentId){
        var downloadData = attachmentService.downloadAttachment(attachmentId);

        // ContentDisposition encodes the file name safely (prevents header injection, supports UTF-8 names)
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(downloadData.fileName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(downloadData.fileType()))
                .body(downloadData.data());
    }

    @PreAuthorize("hasRole('ITSM_ADMIN')")
    @DeleteMapping("/{attachmentId}")
    public ResponseEntity<Void> delete(@PathVariable Long attachmentId){
        attachmentService.deleteAttachment(attachmentId);
        return ResponseEntity.noContent().build();
    }
}
