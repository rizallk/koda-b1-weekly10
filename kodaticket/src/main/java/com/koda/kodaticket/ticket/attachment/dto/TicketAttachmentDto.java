package com.koda.kodaticket.ticket.attachment.dto;

import java.time.Instant;
import java.util.UUID;

import com.koda.kodaticket.ticket.attachment.model.TicketAttachment;

import io.swagger.v3.oas.annotations.media.Schema;

public interface TicketAttachmentDto {
  @Schema(name = "TicketAttachmentResponse")
  record response(
      UUID id,
      long ticketId,
      String originalFilename,
      String contentType,
      long fileSize,
      Instant createdAt) {
    public static response from(TicketAttachment attachment) {
      return new response(attachment.getId(), attachment.getTicketId(), attachment.getOriginalFilename(),
          attachment.getContentType(), attachment.getFileSize(), attachment.getCreatedAt());
    }
  }
}
