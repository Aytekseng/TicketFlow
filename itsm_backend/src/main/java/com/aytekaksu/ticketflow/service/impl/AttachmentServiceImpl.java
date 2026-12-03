package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.dto.response.AttachmentDownloadResponse;
import com.aytekaksu.ticketflow.dto.response.AttachmentResponse;
import com.aytekaksu.ticketflow.entity.Attachment;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.BusinessRuleViolationException;
import com.aytekaksu.ticketflow.exception.ForbiddenException;
import com.aytekaksu.ticketflow.exception.ResourceNotFoundException;
import com.aytekaksu.ticketflow.exception.ValidationException;
import com.aytekaksu.ticketflow.mapper.AttachmentMapper;
import com.aytekaksu.ticketflow.repository.AttachmentRepository;
import com.aytekaksu.ticketflow.service.AttachmentService;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.UserService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Log4j2
@RequiredArgsConstructor
@Service
public class AttachmentServiceImpl implements AttachmentService {
    private final AttachmentRepository attachmentRepository;
    private final AttachmentMapper attachmentMapper;
    private final UserService userService;
    private final TicketAccessService ticketAccessService;

    /** Allowed file extensions and the content type served for each. Executables etc. are rejected. */
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "pdf", "application/pdf",
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "txt", "text/plain",
            "log", "text/plain"
    );
    private static final int MAX_FILE_NAME_LENGTH = 200;

    @Value("${spring.app.upload.dir}")
    private String uploadDir;

    private Path uploadRoot;

    @PostConstruct
    public void init(){
        try{
            uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
            if(!Files.exists(uploadRoot)){
                Files.createDirectories(uploadRoot);
                log.info("Folder has been created: {} ", uploadRoot);
            }
        }
        catch (IOException e){
            log.error("An error is occurred during preparing upload path!", e);
            throw new UncheckedIOException("Upload folder could not be created.", e);
        }
    }

    @Override
    public List<AttachmentResponse> getAttachmentsByTicketUuid(String uuid) {
        ticketAccessService.getAccessibleTicket(uuid);
        List<Attachment> attachments = attachmentRepository.findByTicketUuid(uuid);
        return attachments.stream().map(attachmentMapper::toResponse).toList();
    }

    @Override
    public AttachmentResponse uploadAttachment(String uuid, MultipartFile file) {
        Ticket ticket = ticketAccessService.getAccessibleTicket(uuid);

        if(ticket.isFinalStatus())
            throw new BusinessRuleViolationException("Kapalı veya iptal edilmiş bir bilete dosya eklenemez! Bilet ID: " + uuid);

        if(file == null || file.isEmpty())
            throw new ValidationException("Yüklenecek dosya boş olamaz.");

        String displayName = sanitizeFileName(file.getOriginalFilename());
        String extension = getExtension(displayName);
        String contentType = ALLOWED_TYPES.get(extension);
        if(contentType == null)
            throw new ValidationException("Bu dosya türüne izin verilmiyor. İzin verilen türler: pdf, png, jpg, jpeg, txt, log");

        // The file is stored under a random name; the user-supplied name is only kept in the database.
        String storedFileName = UUID.randomUUID() + "." + extension;
        Path targetLocation = resolveInsideUploadRoot(storedFileName);

        try{
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
        }
        catch (IOException e){
            log.error("File could not be saved physically!", e);
            throw new UncheckedIOException("File uploading error!", e);
        }

        Attachment attachment = Attachment.builder()
                .fileName(displayName)
                .filePath(targetLocation.toString())
                .fileType(contentType)
                .fileSize(file.getSize())
                .ticket(ticket)
                .build();
        Attachment savedAttachment = attachmentRepository.save(attachment);
        log.info("File has been saved successfully: {}", storedFileName);

        return attachmentMapper.toResponse(savedAttachment);
    }

    @Override
    public AttachmentDownloadResponse downloadAttachment(Long attachmentId) {
        Attachment attachment = findAccessibleAttachment(attachmentId);

        Path path = Paths.get(attachment.getFilePath()).toAbsolutePath().normalize();
        if(!path.startsWith(uploadRoot)){
            log.error("Attachment path is outside the upload directory. Attachment ID: {}", attachmentId);
            throw new ResourceNotFoundException("Dosya bulunamadı.");
        }

        try{
            byte[] data = Files.readAllBytes(path);
            return new AttachmentDownloadResponse(data, attachment.getFileName(), attachment.getFileType());
        } catch (IOException e) {
            log.error("An I/O error occurred during reading file. Attachment ID: {}", attachmentId, e);
            throw new UncheckedIOException("An error occurred during downloading.", e);
        }
    }

    @Override
    public void deleteAttachment(Long attachmentId) {
        // Admin-only: enforced by @PreAuthorize on the controller
        Attachment attachment = findAccessibleAttachment(attachmentId);
        User currentUser = userService.getCurrentUser();

        Path path = Paths.get(attachment.getFilePath()).toAbsolutePath().normalize();
        attachmentRepository.delete(attachment);
        try {
            if(path.startsWith(uploadRoot))
                Files.deleteIfExists(path);
        } catch (IOException e) {
            // The database record is already removed; an orphan file on disk is logged, not fatal.
            log.error("File record deleted but physical file could not be removed. Attachment ID: {}", attachmentId, e);
        }
        log.info("Admin deleting action: User ID {} deleted attachment ID {}.", currentUser.getId(), attachmentId);
    }

    private Attachment findAccessibleAttachment(Long attachmentId){
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Dosya bulunamadı."));
        ticketAccessService.checkAccess(attachment.getTicket(), userService.getCurrentUser());
        return attachment;
    }

    private Path resolveInsideUploadRoot(String fileName){
        Path target = uploadRoot.resolve(fileName).normalize();
        if(!target.startsWith(uploadRoot))
            throw new ValidationException("Geçersiz dosya adı.");
        return target;
    }

    /** Strips any directory part, control characters and quotes from a user-supplied file name. */
    private static String sanitizeFileName(String originalFileName){
        if(originalFileName == null || originalFileName.isBlank())
            throw new ValidationException("Dosya adı boş olamaz.");

        String name = originalFileName;
        int lastSeparator = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if(lastSeparator >= 0)
            name = name.substring(lastSeparator + 1);

        name = name.replaceAll("[\\p{Cntrl}\"]", "").trim();
        if(name.isEmpty() || name.equals(".") || name.equals(".."))
            throw new ValidationException("Geçersiz dosya adı.");

        if(name.length() > MAX_FILE_NAME_LENGTH)
            name = name.substring(name.length() - MAX_FILE_NAME_LENGTH);
        return name;
    }

    private static String getExtension(String fileName){
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
