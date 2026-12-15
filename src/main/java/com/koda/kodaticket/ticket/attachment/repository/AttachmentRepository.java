package com.koda.kodaticket.ticket.attachment.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodaticket.ticket.attachment.model.TicketAttachment;

public interface AttachmentRepository extends JpaRepository<TicketAttachment, Long> {

  @EntityGraph(attributePaths = { "uploadedBy", "comment" })
  List<TicketAttachment> findAllByTicketIdOrderByCreatedAtAsc(Long ticketId);

  @EntityGraph(attributePaths = { "ticket", "ticket.requester", "ticket.supportTeam", "comment", "uploadedBy" })
  Optional<TicketAttachment> findWithAccessContextById(Long id);

  boolean existsByUploadedById(Long uploadedById);
}