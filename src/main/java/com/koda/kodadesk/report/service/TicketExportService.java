package com.koda.kodadesk.report.service;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodadesk.ticket.dto.TicketDto;
import com.koda.kodadesk.ticket.model.Ticket;
import com.koda.kodadesk.ticket.service.TicketService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketExportService {

  private final TicketService ticketService;

  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public byte[] exportTicketsCsv(TicketDto.FilterRequest filter) {
    List<Ticket> tickets = ticketService.findAllEntitiesForExport(filter);

    StringBuilder sb = new StringBuilder();
    sb.append(
        "Ticket Number,Title,Type,Priority,Status,Category,Support Team,Requester,Assignee,Created At,Resolved At\n");

    for (Ticket t : tickets) {
      sb.append(escapeCsv(t.getTicketNumber())).append(',')
          .append(escapeCsv(t.getTitle())).append(',')
          .append(escapeCsv(t.getTicketType().name())).append(',')
          .append(escapeCsv(t.getPriority().name())).append(',')
          .append(escapeCsv(t.getStatus().name())).append(',')
          .append(escapeCsv(t.getCategory().getName())).append(',')
          .append(escapeCsv(t.getSupportTeam().getName())).append(',')
          .append(escapeCsv(t.getRequester().getFullName())).append(',')
          .append(escapeCsv(t.getAssignee() != null ? t.getAssignee().getFullName() : "")).append(',')
          .append(escapeCsv(t.getCreatedAt() != null ? t.getCreatedAt().toString() : "")).append(',')
          .append(escapeCsv(t.getResolvedAt() != null ? t.getResolvedAt().toString() : ""))
          .append('\n');
    }

    return sb.toString().getBytes(StandardCharsets.UTF_8);
  }

  private String escapeCsv(String value) {
    if (value == null) {
      return "\"\"";
    }
    String sanitized = value;
    if (!sanitized.isEmpty()) {
      char first = sanitized.charAt(0);
      if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
        sanitized = "'" + sanitized;
      }
    }
    return "\"" + sanitized.replace("\"", "\"\"") + "\"";
  }
}