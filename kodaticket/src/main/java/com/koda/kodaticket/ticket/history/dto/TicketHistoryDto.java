package com.koda.kodaticket.ticket.history.dto;

import java.time.OffsetDateTime;
import java.util.Map;

import com.koda.kodaticket.ticket.history.model.TicketHistory;

public final class TicketHistoryDto {

  private TicketHistoryDto() {
  }

  public record Response(
      Long id,
      Long ticketId,
      Long actorId,
      String actorUsername,
      String actorFullName,
      String action,
      Map<String, Object> oldValues,
      Map<String, Object> newValues,
      String description,
      OffsetDateTime createdAt) {
    public static Response from(TicketHistory history) {
      return new Response(
          history.getId(),
          history.getTicket().getId(),
          history.getActor() != null ? history.getActor().getId() : null,
          history.getActor() != null ? history.getActor().getUsername() : null,
          history.getActor() != null ? history.getActor().getFullName() : null,
          history.getAction(),
          history.getOldValues(),
          history.getNewValues(),
          history.getDescription(),
          history.getCreatedAt());
    }
  }
}