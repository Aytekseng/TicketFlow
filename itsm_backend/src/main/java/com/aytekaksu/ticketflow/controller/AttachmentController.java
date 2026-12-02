package com.aytekaksu.ticketflow.controller;

import com.aytekaksu.ticketflow.dto.response.ApiResponse;
import com.aytekaksu.ticketflow.dto.response.AttachmentResponse;
import com.aytekaksu.ticketflow.service.AttachmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/attachments")
public class AttachmentController {
    private final AttachmentService attachmentService;

    @GetMapping("/ticket/{ticketUuid}")
    public ResponseEntity<ApiResponse<List<AttachmentResponse>>> getByTicket(@PathVariable String ticketUuid){
        return ResponseEntity.ok(ApiResponse.success(attachmentService.getAttachmentsByTicketUuid(ticketUuid),"Ek dosyalar başarıyla listelendi!"));
    }

    @PostMapping(value = "/ticket/{ticketUuid}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AttachmentResponse>> upload(@PathVariable String ticketUuid, @RequestParam("file")MultipartFile file){
        return new ResponseEntity<>(ApiResponse.success(attachmentService.uploadAttachment(ticketUuid,file),"Dosya başarıyla yüklendi!"), HttpStatus.OK);
    }

    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long attachmentId){
        var downloadData = attachmentService.downloadAttachment(attachmentId);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + downloadData.fileName() + "\"")
                .header(HttpHeaders.CONTENT_TYPE, downloadData.fileType())
                .body(downloadData.data());
    }

    @DeleteMapping("/{attachmentId}")
    public ResponseEntity<Void> delete(@PathVariable Long attachmentId){
        attachmentService.deleteAttachment(attachmentId);
        return ResponseEntity.noContent().build();
    }
}
