package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.entity.Attachment;
import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.ForbiddenException;
import com.aytekaksu.ticketflow.exception.ResourceNotFoundException;
import com.aytekaksu.ticketflow.exception.ValidationException;
import com.aytekaksu.ticketflow.mapper.AttachmentMapper;
import com.aytekaksu.ticketflow.repository.AttachmentRepository;
import com.aytekaksu.ticketflow.service.TicketAccessService;
import com.aytekaksu.ticketflow.service.UserService;
import com.aytekaksu.ticketflow.service.impl.AttachmentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static com.aytekaksu.ticketflow.support.Fixtures.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AttachmentServiceImplTest {
    @TempDir Path uploadDir;

    AttachmentRepository repo = mock(AttachmentRepository.class);
    UserService userService = mock(UserService.class);
    TicketAccessService access = mock(TicketAccessService.class);
    AttachmentServiceImpl service;

    User customer = user(1, User.Role.ITSM_USER);
    User admin = user(30, User.Role.ITSM_ADMIN);
    Ticket ticket = ticket("T", customer, Ticket.Status.NEW, null);

    @BeforeEach void setUp() {
        service = new AttachmentServiceImpl(repo, mock(AttachmentMapper.class), userService, access);
        ReflectionTestUtils.setField(service, "uploadDir", uploadDir.toString());
        service.init();
        when(access.getAccessibleTicket("T")).thenReturn(ticket);
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(userService.getCurrentUser()).thenReturn(customer);
    }

    @Test void rejectsExecutable() {
        var f = new MockMultipartFile("file", "virus.exe", "application/octet-stream", new byte[]{1});
        assertThatThrownBy(() -> service.uploadAttachment("T", f)).isInstanceOf(ValidationException.class);
    }

    @Test void rejectsDocxAndNoExtension() {
        assertThatThrownBy(() -> service.uploadAttachment("T", new MockMultipartFile("file", "a.docx", null, new byte[]{1})))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.uploadAttachment("T", new MockMultipartFile("file", "README", null, new byte[]{1})))
                .isInstanceOf(ValidationException.class);
    }

    @Test void rejectsEmptyFile() {
        var f = new MockMultipartFile("file", "a.png", "image/png", new byte[0]);
        assertThatThrownBy(() -> service.uploadAttachment("T", f)).isInstanceOf(ValidationException.class);
    }

    @Test void pathTraversalNameIsNeutralized() throws Exception {
        var f = new MockMultipartFile("file", "..\\..\\evil.PNG", "text/html", new byte[]{1, 2, 3});
        service.uploadAttachment("T", f);

        var captor = ArgumentCaptor.forClass(Attachment.class);
        verify(repo).save(captor.capture());
        Attachment saved = captor.getValue();
        Path stored = Path.of(saved.getFilePath());

        assertThat(saved.getFileName()).isEqualTo("evil.PNG");
        assertThat(saved.getFileType()).isEqualTo("image/png");            // from extension, not client's text/html
        assertThat(stored.getParent()).isEqualTo(uploadDir.toAbsolutePath().normalize());
        assertThat(stored.getFileName().toString()).matches("[0-9a-f-]{36}\\.png");
        assertThat(Files.readAllBytes(stored)).containsExactly(1, 2, 3);
    }

    @Test void downloadChecksTicketAccess() {
        Attachment a = Attachment.builder().id(5L).ticket(ticket).fileName("x.png").fileType("image/png")
                .filePath(uploadDir.resolve("x.png").toString()).build();
        when(repo.findById(5L)).thenReturn(Optional.of(a));
        doThrow(new ForbiddenException()).when(access).checkAccess(ticket, customer);
        assertThatThrownBy(() -> service.downloadAttachment(5L)).isInstanceOf(ForbiddenException.class);
    }

    @Test void downloadRefusesPathOutsideUploadDir() {
        Attachment a = Attachment.builder().id(6L).ticket(ticket).fileName("x").fileType("text/plain")
                .filePath(uploadDir.getParent().resolve("secret.txt").toString()).build();
        when(repo.findById(6L)).thenReturn(Optional.of(a));
        assertThatThrownBy(() -> service.downloadAttachment(6L)).isInstanceOf(ResourceNotFoundException.class);
    }

    // Admin-only rule is now on the controller (@PreAuthorize), verified in CommentAndRoleRulesTest
    @Test void deleteRemovesRecordAndFile() throws Exception {
        Path file = Files.writeString(uploadDir.resolve("f.txt"), "x");
        Attachment a = Attachment.builder().id(7L).ticket(ticket).fileName("f.txt").fileType("text/plain")
                .filePath(file.toString()).build();
        when(repo.findById(7L)).thenReturn(Optional.of(a));

        when(userService.getCurrentUser()).thenReturn(admin);
        service.deleteAttachment(7L);
        verify(repo).delete(a);
        assertThat(file).doesNotExist();
    }
}
