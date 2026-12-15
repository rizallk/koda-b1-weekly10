package com.koda.kodaticket.ticket.attachment.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodaticket.ticket.attachment.model.TicketAttachment;

public interface AttachmentRepository extends JpaRepository<TicketAttachment, UUID> {
  Optional<TicketAttachment> findByIdAndTicketId(
      UUID id, Long ticketId);
}
