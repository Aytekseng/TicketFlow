package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.dto.response.AttachmentDownloadResponse;
import com.aytekaksu.ticketflow.dto.response.AttachmentResponse;
import com.aytekaksu.ticketflow.entity.Attachment;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.BusinessRuleViolationException;
import com.aytekaksu.ticketflow.exception.ResourceNotFoundException;
import com.aytekaksu.ticketflow.mapper.AttachmentMapper;
import com.aytekaksu.ticketflow.repository.AttachmentRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.service.AttachmentService;
import com.aytekaksu.ticketflow.service.UserService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Log4j2
@RequiredArgsConstructor
@Service
public class AttachmentServiceImpl implements AttachmentService {
    private final TicketRepository ticketRepository;
    private final AttachmentRepository attachmentRepository;
    private final AttachmentMapper attachmentMapper;
    private final UserService userService;

    @Value("${spring.app.upload.dir}")
    private String uploadDir;

    @PostConstruct
    public void init(){
        try{
            Path root = Paths.get(uploadDir);
            if(!Files.exists(root)){
                Files.createDirectories(root);
                log.info("Folder has been created: {} ", uploadDir);
            }
        }
        catch (IOException e){
            log.error("An error is occurred during preparing upload path!", e);
            throw new RuntimeException("Upload folder could not be created.", e);
        }
    }

    @Override
    public List<AttachmentResponse> getAttachmentsByTicketUuid(String uuid) {
        if(uuid.isEmpty() || !(ticketRepository.existsByUuid(uuid))){
            throw new BusinessRuleViolationException("Ticket can not be found!");
        }
        List<Attachment> attachments = attachmentRepository.findByTicketUuid(uuid);
        return attachments.stream().map(attachmentMapper::toResponse).toList();
    }

    @Override
    public AttachmentResponse uploadAttachment(String uuid, MultipartFile file) {
        Ticket ticket = ticketRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket could not be found."));
        String originalFileName = file.getOriginalFilename();
        String uniqueFileName = UUID.randomUUID().toString() + "_" + originalFileName;
        try{
            Path targetLocation = Paths.get(uploadDir).resolve(uniqueFileName);
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

            Attachment attachment = Attachment.builder()
                    .fileName(originalFileName)
                    .filePath(targetLocation.toString())
                    .fileType(file.getContentType())
                    .fileSize(file.getSize())
                    .ticket(ticket)
                    .build();
            Attachment savedAttachment = attachmentRepository.save(attachment);
            log.info("File has been saved successfully: {}",uniqueFileName);

            return attachmentMapper.toResponse(savedAttachment);
        }
        catch (IOException e){
            log.error("File could not be saved physically!", e);
            throw new RuntimeException("File uploading error!",e);
        }
    }

    @Override
    public AttachmentDownloadResponse downloadAttachment(Long attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("File could not be found."));

        String filePath = attachment.getFilePath();
        Path path = Paths.get(filePath);
        try{
            byte[] data = Files.readAllBytes(path);
            return new AttachmentDownloadResponse(data,attachment.getFileName(),attachment.getFileType());
        } catch (IOException e) {
            log.error("An I/O error occurred during reading file: {}",filePath,e);
            throw new RuntimeException("An error occurred during downloading: ",e);
        }
    }

    @Override
    public void deleteAttachment(Long attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId)
                        .orElseThrow(() ->new ResourceNotFoundException("File could not be found."));

        User currentUser = userService.getCurrentUser();
        if (currentUser.getRole() != User.Role.ITSM_ADMIN)
            throw new BusinessRuleViolationException("Unauthorized Action: Files is deleted only by admins.");

        String filePath = attachment.getFilePath();
        try {
            Path path = Paths.get(filePath);
            Files.deleteIfExists(path);
            attachmentRepository.delete(attachment);
            log.info("Admin deleting action: User {} (ID: {}), deleted file which name is {}.",currentUser.getFullName(),currentUser.getId(),attachment.getFileName());
        } catch (Exception e) {
            log.error("An I/O error occurred during removing file: {}",filePath,e);
            throw new RuntimeException("An error occurred during removing: ",e);
        }
    }
}
