package com.koda.kodadesk.ticket.attachment.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.koda.kodadesk.storage.exception.AttachmentException;
import com.koda.kodadesk.storage.exception.AttachmentNotFoundException;
import com.koda.kodadesk.storage.model.AllowedFileType;
import com.koda.kodadesk.storage.service.FileStorageService;
import com.koda.kodadesk.storage.service.FileValidationService;
import com.koda.kodadesk.ticket.attachment.dto.TicketAttachmentDto;
import com.koda.kodadesk.ticket.attachment.model.AttachmentDownload;
import com.koda.kodadesk.ticket.attachment.model.TicketAttachment;
import com.koda.kodadesk.ticket.attachment.repository.AttachmentRepository;
import com.koda.kodadesk.ticket.comment.exception.TicketCommentNotFoundException;
import com.koda.kodadesk.ticket.comment.model.TicketComment;
import com.koda.kodadesk.ticket.comment.repository.TicketCommentRepository;
import com.koda.kodadesk.ticket.model.Ticket;
import com.koda.kodadesk.ticket.service.TicketService;
import com.koda.kodadesk.user.model.User;
import com.koda.kodadesk.user.service.CurrentUserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketAttachmentService {

  private final AttachmentRepository attachmentRepository;
  private final TicketCommentRepository commentRepository;
  private final TicketService ticketService;
  private final CurrentUserService currentUserService;
  private final FileValidationService fileValidationService;
  private final FileStorageService fileStorageService;

  @Transactional
  public TicketAttachmentDto.Response upload(Long ticketId, Long commentId, MultipartFile file) {
    User currentUser = currentUserService.getCurrentUser();
    Ticket ticket = ticketService.getTicketWithAccessCheck(ticketId, currentUser);

    TicketComment comment = null;
    if (commentId != null) {
      comment = commentRepository.findWithTicketById(commentId)
          .orElseThrow(
              () -> new TicketCommentNotFoundException("Komentar dengan ID " + commentId + " tidak ditemukan"));
      if (!comment.getTicket().getId().equals(ticketId)) {
        throw new AttachmentException(HttpStatus.BAD_REQUEST, "Komentar tidak berada pada tiket yang dimaksud");
      }
      if (Boolean.TRUE.equals(comment.getIsInternal())
          && !currentUserService.canViewInternalNotes(currentUser, ticket)) {
        throw new AccessDeniedException("Anda tidak berhak melampirkan file pada internal note");
      }
    }

    AllowedFileType allowedType = fileValidationService.validateRequest(file);
    String originalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "attachment";
    String extension = extractExtension(originalFilename);

    UUID fileId = UUID.randomUUID();
    String storedFilename = fileId + "." + extension;

    try {
      Path tempFile = Files.createTempFile("kodadesk-upload-", "." + extension);
      String checksum;

      try {
        file.transferTo(tempFile);
        fileValidationService.validateContent(tempFile, allowedType);
        checksum = computeSha256(tempFile);
        fileStorageService.store(fileId, tempFile);
      } finally {
        Files.deleteIfExists(tempFile);
      }

      TicketAttachment attachment = TicketAttachment.builder()
          .ticket(ticket)
          .comment(comment)
          .uploadedBy(currentUser)
          .originalFilename(originalFilename)
          .storedFilename(storedFilename)
          .storagePath(fileId.toString())
          .contentType(allowedType.contentType())
          .fileExtension(extension)
          .fileSize(file.getSize())
          .checksum(checksum)
          .build();

      try {
        return TicketAttachmentDto.Response.from(attachmentRepository.save(attachment));
      } catch (RuntimeException ex) {
        try {
          fileStorageService.delete(fileId);
        } catch (IOException ignored) {
        }
        throw ex;
      }
    } catch (IOException ex) {
      throw new AttachmentException("Gagal menyimpan file lampiran", ex);
    }
  }

  @Transactional(readOnly = true)
  public List<TicketAttachmentDto.Response> listByTicket(Long ticketId) {
    User currentUser = currentUserService.getCurrentUser();
    Ticket ticket = ticketService.getTicketWithAccessCheck(ticketId, currentUser);
    boolean canViewInternal = currentUserService.canViewInternalNotes(currentUser, ticket);

    return attachmentRepository.findAllByTicketIdOrderByCreatedAtAsc(ticketId).stream()
        .filter(att -> att.getComment() == null
            || !Boolean.TRUE.equals(att.getComment().getIsInternal())
            || canViewInternal)
        .map(TicketAttachmentDto.Response::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public AttachmentDownload download(Long ticketId, Long attachmentId) {
    User currentUser = currentUserService.getCurrentUser();
    TicketAttachment attachment = attachmentRepository.findWithAccessContextById(attachmentId)
        .orElseThrow(
            () -> new AttachmentNotFoundException("Attachment dengan ID " + attachmentId + " tidak ditemukan"));

    Ticket ticket = attachment.getTicket();
    if (!ticket.getId().equals(ticketId)) {
      throw new AttachmentException(HttpStatus.BAD_REQUEST, "Attachment tidak terdaftar pada tiket ini");
    }
    if (!currentUserService.canViewTicket(currentUser, ticket)) {
      throw new AccessDeniedException("Anda tidak memiliki hak akses untuk mengunduh lampiran ini");
    }
    if (attachment.getComment() != null
        && Boolean.TRUE.equals(attachment.getComment().getIsInternal())
        && !currentUserService.canViewInternalNotes(currentUser, ticket)) {
      throw new AccessDeniedException("Lampiran ini terikat pada internal note yang bersifat terbatas");
    }

    try {
      UUID fileId = extractFileId(attachment.getStoredFilename());
      Resource resource = fileStorageService.load(fileId);
      return new AttachmentDownload(resource, attachment.getOriginalFilename(), attachment.getContentType());
    } catch (IOException ex) {
      throw new AttachmentException("Gagal memuat file lampiran", ex);
    }
  }

  private UUID extractFileId(String storedFilename) {
    int dotIndex = storedFilename.indexOf('.');
    String uuidPart = dotIndex > 0 ? storedFilename.substring(0, dotIndex) : storedFilename;
    return UUID.fromString(uuidPart);
  }

  private String extractExtension(String filename) {
    int dotIndex = filename.lastIndexOf('.');
    if (dotIndex < 0 || dotIndex == filename.length() - 1) {
      throw new AttachmentException(HttpStatus.BAD_REQUEST, "Ekstensi file tidak valid");
    }
    return filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
  }

  private String computeSha256(Path filePath) {
    try (InputStream is = Files.newInputStream(filePath)) {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] buffer = new byte[8192];
      int read;
      while ((read = is.read(buffer)) != -1) {
        digest.update(buffer, 0, read);
      }
      return HexFormat.of().formatHex(digest.digest());
    } catch (Exception ex) {
      throw new AttachmentException("Gagal menghitung checksum file", ex);
    }
  }
}