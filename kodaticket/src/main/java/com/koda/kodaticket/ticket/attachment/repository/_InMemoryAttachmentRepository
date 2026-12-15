package com.koda.kodaticket.ticket.attachment.repository;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.stereotype.Repository;

import com.koda.kodaticket.ticket.attachment.model.TicketAttachment;

@Repository
public class InMemoryAttachmentRepository implements AttachmentRepository {
  private final ConcurrentMap<UUID, TicketAttachment> attachments = new ConcurrentHashMap<>();

  @Override
  public boolean insertIfAbsent(TicketAttachment attachment) {
    return attachments.putIfAbsent(attachment.id(), attachment) == null;
  }

  @Override
  public Optional<TicketAttachment> findById(UUID fileId) {
    return Optional.ofNullable(attachments.get(fileId));
  }

}
