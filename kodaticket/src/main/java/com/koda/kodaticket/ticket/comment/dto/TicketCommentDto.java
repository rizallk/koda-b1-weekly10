package com.koda.kodaticket.ticket.comment.dto;

import java.time.OffsetDateTime;

import com.koda.kodaticket.ticket.comment.model.TicketComment;

import jakarta.validation.constraints.NotBlank;

public final class TicketCommentDto {

  private TicketCommentDto() {
  }

  public record CreateRequest(
      @NotBlank String content,
      Boolean isInternal) {
  }

  public record Response(
      Long id,
      Long ticketId,
      Long authorId,
      String authorUsername,
      String authorFullName,
      String content,
      Boolean isInternal,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt) {
    public static Response from(TicketComment comment) {
      return new Response(
          comment.getId(),
          comment.getTicket().getId(),
          comment.getAuthor().getId(),
          comment.getAuthor().getUsername(),
          comment.getAuthor().getFullName(),
          comment.getContent(),
          comment.getIsInternal(),
          comment.getCreatedAt(),
          comment.getUpdatedAt());
    }
  }
}