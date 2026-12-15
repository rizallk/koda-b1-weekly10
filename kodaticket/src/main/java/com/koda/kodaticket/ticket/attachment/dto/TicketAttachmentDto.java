package com.koda.kodaticket.ticket.attachment.dto;

import java.time.OffsetDateTime;

import com.koda.kodaticket.ticket.attachment.model.TicketAttachment;

public final class TicketAttachmentDto {

  private TicketAttachmentDto() {
  }

  public record Response(
      Long id,
      Long ticketId,
      Long commentId,
      Long uploadedById,
      String uploadedByUsername,
      String originalFilename,
      String contentType,
      String fileExtension,
      Long fileSize,
      String checksum,
      OffsetDateTime createdAt) {
    public static Response from(TicketAttachment attachment) {
      return new Response(
          attachment.getId(),
          attachment.getTicket().getId(),
          attachment.getComment() != null ? attachment.getComment().getId() : null,
          attachment.getUploadedBy().getId(),
          attachment.getUploadedBy().getUsername(),
          attachment.getOriginalFilename(),
          attachment.getContentType(),
          attachment.getFileExtension(),
          attachment.getFileSize(),
          attachment.getChecksum(),
          attachment.getCreatedAt());
    }
  }
}