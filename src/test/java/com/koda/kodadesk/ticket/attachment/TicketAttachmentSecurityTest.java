package com.koda.kodadesk.ticket.attachment;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;

import com.koda.kodadesk.category.model.Category;
import com.koda.kodadesk.storage.exception.AttachmentException;
import com.koda.kodadesk.storage.model.AllowedFileType;
import com.koda.kodadesk.storage.service.FileStorageService;
import com.koda.kodadesk.storage.service.FileValidationService;
import com.koda.kodadesk.support.TestDataFactory;
import com.koda.kodadesk.team.model.SupportTeam;
import com.koda.kodadesk.ticket.attachment.model.TicketAttachment;
import com.koda.kodadesk.ticket.attachment.repository.AttachmentRepository;
import com.koda.kodadesk.ticket.attachment.service.TicketAttachmentService;
import com.koda.kodadesk.ticket.comment.model.TicketComment;
import com.koda.kodadesk.ticket.comment.repository.TicketCommentRepository;
import com.koda.kodadesk.ticket.model.Ticket;
import com.koda.kodadesk.ticket.service.TicketService;
import com.koda.kodadesk.user.model.Role;
import com.koda.kodadesk.user.model.User;
import com.koda.kodadesk.user.service.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class TicketAttachmentSecurityTest {

    @Mock
    private AttachmentRepository attachmentRepository;
    @Mock
    private TicketCommentRepository commentRepository;
    @Mock
    private TicketService ticketService;
    @Mock
    private CurrentUserService currentUserService;
    @Mock
    private FileValidationService fileValidationService;
    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private TicketAttachmentService ticketAttachmentService;

    private User ownerRequester;
    private User otherRequester;
    private User teamAgent;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        Role reqRole = TestDataFactory.role(1L, "REQUESTER");
        Role agentRole = TestDataFactory.role(2L, "AGENT");

        ownerRequester = TestDataFactory.user(1L, "owner.req", "owner@koda.local", true, reqRole);
        otherRequester = TestDataFactory.user(99L, "intruder.req", "intruder@koda.local", true, reqRole);
        teamAgent = TestDataFactory.user(3L, "budi.agent", "agent@koda.local", true, agentRole);

        SupportTeam team = TestDataFactory.supportTeam(10L, "IT Support", true);
        Category category = TestDataFactory.category(100L, "Hardware", team, true);
        ticket = TestDataFactory.ticket(50L, "TKT-050", ownerRequester, category, team, teamAgent,
                Ticket.TicketStatus.OPEN);
    }

    @Test
    @DisplayName("Upload Attachment: menolak file jika FileValidationService mendeteksi ekstensi/tipe tidak diizinkan")
    void upload_WhenFileValidationFails_ShouldThrowAttachmentException() throws Exception {
        MockMultipartFile spoofedExe = new MockMultipartFile(
                "file", "payload.exe", "application/octet-stream", new byte[] { 0x4D, 0x5A });

        when(currentUserService.getCurrentUser()).thenReturn(ownerRequester);
        when(ticketService.getTicketWithAccessCheck(50L, ownerRequester)).thenReturn(ticket);
        doThrow(new AttachmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "File extension is not allowed"))
                .when(fileValidationService).validateRequest(spoofedExe);

        assertThatThrownBy(() -> ticketAttachmentService.upload(50L, null, spoofedExe))
                .isInstanceOf(AttachmentException.class);
        verify(fileStorageService, never()).store(any(), any());
    }

    @Test
    @DisplayName("Upload Attachment: menolak file jika magic bytes / isi file tidak sesuai ekstensi")
    void upload_WhenFileContentValidationFails_ShouldThrowAttachmentException() throws Exception {
        MockMultipartFile spoofedPng = new MockMultipartFile(
                "file", "payload.png", "image/png", new byte[] { 0x4D, 0x5A, 0x00, 0x01 });

        when(currentUserService.getCurrentUser()).thenReturn(ownerRequester);
        when(ticketService.getTicketWithAccessCheck(50L, ownerRequester)).thenReturn(ticket);
        when(fileValidationService.validateRequest(spoofedPng)).thenReturn(AllowedFileType.PNG);
        doThrow(new AttachmentException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Detected file type does not match"))
                .when(fileValidationService).validateContent(any(), eq(AllowedFileType.PNG));

        assertThatThrownBy(() -> ticketAttachmentService.upload(50L, null, spoofedPng))
                .isInstanceOf(AttachmentException.class);
        verify(fileStorageService, never()).store(any(), any());
    }

    @Test
    @DisplayName("Download Attachment: requester lain tidak boleh mengunduh lampiran milik requester lain")
    void download_ByAnotherRequester_ShouldThrowAccessDenied() throws Exception {
        TicketAttachment attachment = new TicketAttachment();
        attachment.setId(7L);
        attachment.setTicket(ticket);
        attachment.setOriginalFilename("screenshot-error.png");
        attachment.setStoredFilename("uuid-screenshot-error.png");

        when(currentUserService.getCurrentUser()).thenReturn(otherRequester);
        when(attachmentRepository.findWithAccessContextById(7L)).thenReturn(Optional.of(attachment));
        when(currentUserService.canViewTicket(otherRequester, ticket)).thenReturn(false);

        assertThatThrownBy(() -> ticketAttachmentService.download(50L, 7L))
                .isInstanceOf(AccessDeniedException.class);
        verify(fileStorageService, never()).load(any());
    }

    @Test
    @DisplayName("Download Attachment: pemilik ticket tidak boleh mengunduh lampiran yang melekat pada internal note")
    void download_InternalCommentAttachmentByRequester_ShouldThrowAccessDenied() throws Exception {
        TicketComment internalNote = TestDataFactory.comment(12L, ticket, teamAgent, "Log server internal", true);
        TicketAttachment internalAttachment = new TicketAttachment();
        internalAttachment.setId(8L);
        internalAttachment.setTicket(ticket);
        internalAttachment.setComment(internalNote);
        internalAttachment.setOriginalFilename("heap-dump.png");
        internalAttachment.setStoredFilename("uuid-heap-dump.png");

        when(currentUserService.getCurrentUser()).thenReturn(ownerRequester);
        when(attachmentRepository.findWithAccessContextById(8L)).thenReturn(Optional.of(internalAttachment));
        when(currentUserService.canViewTicket(ownerRequester, ticket)).thenReturn(true);
        when(currentUserService.canViewInternalNotes(ownerRequester, ticket)).thenReturn(false);

        assertThatThrownBy(() -> ticketAttachmentService.download(50L, 8L))
                .isInstanceOf(AccessDeniedException.class);
        verify(fileStorageService, never()).load(any());
    }
}