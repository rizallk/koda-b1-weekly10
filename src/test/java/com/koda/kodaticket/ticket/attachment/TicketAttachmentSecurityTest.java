package com.koda.kodaticket.ticket.attachment;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.storage.exception.AttachmentException;
import com.koda.kodaticket.storage.service.FileStorageService;
import com.koda.kodaticket.storage.service.FileValidationService;
import com.koda.kodaticket.support.TestDataFactory;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.team.repository.SupportTeamMemberRepository;
import com.koda.kodaticket.ticket.attachment.model.TicketAttachment;
import com.koda.kodaticket.ticket.attachment.repository.AttachmentRepository;
import com.koda.kodaticket.ticket.attachment.service.TicketAttachmentService;
import com.koda.kodaticket.ticket.comment.model.TicketComment;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.ticket.repository.TicketRepository;
import com.koda.kodaticket.user.model.Role;
import com.koda.kodaticket.user.model.User;
import com.koda.kodaticket.user.service.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class TicketAttachmentSecurityTest {

  @Mock
  private AttachmentRepository attachmentRepository;
  @Mock
  private TicketRepository ticketRepository;
  @Mock
  private SupportTeamMemberRepository supportTeamMemberRepository;
  @Mock
  private FileValidationService fileValidationService;
  @Mock
  private FileStorageService fileStorageService;
  @Mock
  private CurrentUserService currentUserService;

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
  @DisplayName("Upload Attachment: menolak file jika FileValidationService mendeteksi konten berbahaya")
  void upload_WhenFileValidationFails_ShouldThrowAttachmentException() {
    MockMultipartFile spoofedPdf = new MockMultipartFile(
        "file", "payload.pdf", "application/pdf", new byte[] { 0x4D, 0x5A });

    when(currentUserService.getCurrentUser()).thenReturn(ownerRequester);
    when(ticketRepository.findById(50L)).thenReturn(Optional.of(ticket));
    doThrow(new AttachmentException("Tipe konten file tidak diizinkan"))
        .when(fileValidationService).validate(spoofedPdf);

    assertThatThrownBy(() -> ticketAttachmentService.upload(50L, spoofedPdf, null))
        .isInstanceOf(AttachmentException.class);
    verify(fileStorageService, never()).store(any(), any());
  }

  @Test
  @DisplayName("Download Attachment: requester lain tidak boleh mengunduh lampiran milik requester lain")
  void download_ByAnotherRequester_ShouldThrowAccessDenied() {
    TicketAttachment attachment = new TicketAttachment();
    attachment.setId(7L);
    attachment.setTicket(ticket);
    attachment.setOriginalFilename("screenshot-error.png");
    attachment.setStoredFilename("uuid-screenshot-error.png");

    when(currentUserService.getCurrentUser()).thenReturn(otherRequester);
    when(ticketRepository.findById(50L)).thenReturn(Optional.of(ticket));
    when(attachmentRepository.findById(7L)).thenReturn(Optional.of(attachment));

    assertThatThrownBy(() -> ticketAttachmentService.download(50L, 7L))
        .isInstanceOf(AccessDeniedException.class);
    verify(fileStorageService, never()).loadAsResource(any());
  }

  @Test
  @DisplayName("Download Attachment: pemilik ticket tidak boleh mengunduh lampiran yang melekat pada internal note")
  void download_InternalCommentAttachmentByRequester_ShouldThrowAccessDenied() {
    TicketComment internalNote = TestDataFactory.comment(12L, ticket, teamAgent, "Log server internal", true);
    TicketAttachment internalAttachment = new TicketAttachment();
    internalAttachment.setId(8L);
    internalAttachment.setTicket(ticket);
    internalAttachment.setComment(internalNote);
    internalAttachment.setOriginalFilename("heap-dump.txt");
    internalAttachment.setStoredFilename("uuid-heap-dump.txt");

    when(currentUserService.getCurrentUser()).thenReturn(ownerRequester);
    when(ticketRepository.findById(50L)).thenReturn(Optional.of(ticket));
    when(attachmentRepository.findById(8L)).thenReturn(Optional.of(internalAttachment));

    assertThatThrownBy(() -> ticketAttachmentService.download(50L, 8L))
        .isInstanceOf(AccessDeniedException.class);
    verify(fileStorageService, never()).loadAsResource(any());
  }
}