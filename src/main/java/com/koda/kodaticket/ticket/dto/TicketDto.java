package com.koda.kodaticket.ticket.dto;

import java.time.OffsetDateTime;
import java.util.Map;

import com.koda.kodaticket.ticket.model.Ticket;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class TicketDto {

  private TicketDto() {
  }

  public record CreateRequest(
      @NotNull Long categoryId,
      @NotBlank @Size(max = 200) String title,
      @NotBlank String description,
      @NotNull Ticket.TicketType ticketType,
      @NotNull Ticket.TicketPriority priority) {
  }

  public record AssignRequest(
      @NotNull Long assigneeId,
      @NotNull Long version) {
  }

  public record VersionedActionRequest(
      Long version) {
  }

  public record HoldRequest(
      @NotBlank String pendingReason,
      Long version) {
  }

  public record ResolveRequest(
      @NotBlank String resolutionSummary,
      Long version) {
  }

  public record ReopenRequest(
      String reason,
      Long version) {
  }

  public record CancelRequest(
      @NotBlank String cancellationReason,
      Long version) {
  }

  public record FilterRequest(
      String keyword,
      Long categoryId,
      Ticket.TicketType ticketType,
      Ticket.TicketPriority priority,
      Ticket.TicketStatus status,
      Long supportTeamId,
      Long assigneeId,
      OffsetDateTime createdFrom,
      OffsetDateTime createdTo) {
  }

  public record UserRef(Long id, String username, String fullName) {
  }

  public record CategoryRef(Long id, String code, String name) {
  }

  public record SupportTeamRef(Long id, String code, String name) {
  }

  public record SummaryItem(
      Long id,
      String ticketNumber,
      String title,
      Ticket.TicketType ticketType,
      Ticket.TicketPriority priority,
      Ticket.TicketStatus status,
      Long version,
      UserRef requester,
      UserRef assignee,
      CategoryRef category,
      SupportTeamRef supportTeam,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt) {
    public static SummaryItem from(Ticket ticket) {
      return new SummaryItem(
          ticket.getId(),
          ticket.getTicketNumber(),
          ticket.getTitle(),
          ticket.getTicketType(),
          ticket.getPriority(),
          ticket.getStatus(),
          ticket.getVersion(),
          new UserRef(
              ticket.getRequester().getId(),
              ticket.getRequester().getUsername(),
              ticket.getRequester().getFullName()),
          ticket.getAssignee() == null ? null
              : new UserRef(
                  ticket.getAssignee().getId(),
                  ticket.getAssignee().getUsername(),
                  ticket.getAssignee().getFullName()),
          new CategoryRef(
              ticket.getCategory().getId(),
              ticket.getCategory().getCode(),
              ticket.getCategory().getName()),
          new SupportTeamRef(
              ticket.getSupportTeam().getId(),
              ticket.getSupportTeam().getCode(),
              ticket.getSupportTeam().getName()),
          ticket.getCreatedAt(),
          ticket.getUpdatedAt());
    }
  }

  public record DetailResponse(
      Long id,
      String ticketNumber,
      String title,
      String description,
      Ticket.TicketType ticketType,
      Ticket.TicketPriority priority,
      Ticket.TicketStatus status,
      String pendingReason,
      String resolutionSummary,
      String cancellationReason,
      Long version,
      UserRef requester,
      UserRef assignee,
      CategoryRef category,
      SupportTeamRef supportTeam,
      OffsetDateTime assignedAt,
      OffsetDateTime startedAt,
      OffsetDateTime resolvedAt,
      OffsetDateTime closedAt,
      OffsetDateTime cancelledAt,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt) {
    public static DetailResponse from(Ticket ticket) {
      return new DetailResponse(
          ticket.getId(),
          ticket.getTicketNumber(),
          ticket.getTitle(),
          ticket.getDescription(),
          ticket.getTicketType(),
          ticket.getPriority(),
          ticket.getStatus(),
          ticket.getPendingReason(),
          ticket.getResolutionSummary(),
          ticket.getCancellationReason(),
          ticket.getVersion(),
          new UserRef(
              ticket.getRequester().getId(),
              ticket.getRequester().getUsername(),
              ticket.getRequester().getFullName()),
          ticket.getAssignee() == null ? null
              : new UserRef(
                  ticket.getAssignee().getId(),
                  ticket.getAssignee().getUsername(),
                  ticket.getAssignee().getFullName()),
          new CategoryRef(
              ticket.getCategory().getId(),
              ticket.getCategory().getCode(),
              ticket.getCategory().getName()),
          new SupportTeamRef(
              ticket.getSupportTeam().getId(),
              ticket.getSupportTeam().getCode(),
              ticket.getSupportTeam().getName()),
          ticket.getAssignedAt(),
          ticket.getStartedAt(),
          ticket.getResolvedAt(),
          ticket.getClosedAt(),
          ticket.getCancelledAt(),
          ticket.getCreatedAt(),
          ticket.getUpdatedAt());
    }
  }

  public record StatusSummaryResponse(
      long totalTickets,
      Map<Ticket.TicketStatus, Long> countsByStatus) {
  }
}