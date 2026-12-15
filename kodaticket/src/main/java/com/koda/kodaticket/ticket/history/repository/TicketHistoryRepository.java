package com.koda.kodaticket.ticket.history.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodaticket.ticket.history.model.TicketHistory;

public interface TicketHistoryRepository extends JpaRepository<TicketHistory, Long> {

  @EntityGraph(attributePaths = "actor")
  List<TicketHistory> findAllByTicketIdOrderByCreatedAtAsc(Long ticketId);

  boolean existsByActorId(Long actorId);
}