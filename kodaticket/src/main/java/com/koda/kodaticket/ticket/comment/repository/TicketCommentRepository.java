package com.koda.kodaticket.ticket.comment.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodaticket.ticket.comment.model.TicketComment;

public interface TicketCommentRepository extends JpaRepository<TicketComment, Long> {

  @EntityGraph(attributePaths = "author")
  List<TicketComment> findAllByTicketIdOrderByCreatedAtAsc(Long ticketId);

  @EntityGraph(attributePaths = "author")
  List<TicketComment> findAllByTicketIdAndIsInternalFalseOrderByCreatedAtAsc(Long ticketId);

  @EntityGraph(attributePaths = { "ticket", "ticket.supportTeam", "ticket.requester", "author" })
  Optional<TicketComment> findWithTicketById(Long id);

  boolean existsByAuthorId(Long authorId);
}