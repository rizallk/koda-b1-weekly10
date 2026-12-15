package com.koda.kodaticket.ticket.history.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodaticket.ticket.history.dto.TicketHistoryDto;
import com.koda.kodaticket.ticket.history.model.TicketHistory;
import com.koda.kodaticket.ticket.history.repository.TicketHistoryRepository;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.user.model.User;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketHistoryService {

  private final TicketHistoryRepository historyRepository;

  @Transactional(propagation = Propagation.MANDATORY)
  public void record(
      Ticket ticket,
      User actor,
      String action,
      Map<String, Object> oldValues,
      Map<String, Object> newValues,
      String description) {
    TicketHistory history = TicketHistory.builder()
        .ticket(ticket)
        .actor(actor)
        .action(action)
        .oldValues(oldValues)
        .newValues(newValues)
        .description(description)
        .build();
    historyRepository.save(history);
  }

  @Transactional(readOnly = true)
  public List<TicketHistoryDto.Response> findByTicketId(Long ticketId) {
    return historyRepository.findAllByTicketIdOrderByCreatedAtAsc(ticketId).stream()
        .map(TicketHistoryDto.Response::from)
        .toList();
  }
}