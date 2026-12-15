package com.koda.kodaticket.ticket.comment.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodaticket.ticket.comment.dto.TicketCommentDto;
import com.koda.kodaticket.ticket.comment.model.TicketComment;
import com.koda.kodaticket.ticket.comment.repository.TicketCommentRepository;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.ticket.service.TicketService;
import com.koda.kodaticket.user.model.User;
import com.koda.kodaticket.user.service.CurrentUserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketCommentService {

  private final TicketCommentRepository commentRepository;
  private final TicketService ticketService;
  private final CurrentUserService currentUserService;

  @Transactional(readOnly = true)
  public List<TicketCommentDto.Response> findByTicketId(Long ticketId) {
    User currentUser = currentUserService.getCurrentUser();
    Ticket ticket = ticketService.getTicketWithAccessCheck(ticketId, currentUser);

    List<TicketComment> comments = currentUserService.canViewInternalNotes(currentUser, ticket)
        ? commentRepository.findAllByTicketIdOrderByCreatedAtAsc(ticketId)
        : commentRepository.findAllByTicketIdAndIsInternalFalseOrderByCreatedAtAsc(ticketId);

    return comments.stream().map(TicketCommentDto.Response::from).toList();
  }

  @Transactional
  public TicketCommentDto.Response create(Long ticketId, TicketCommentDto.CreateRequest request) {
    User currentUser = currentUserService.getCurrentUser();
    Ticket ticket = ticketService.getTicketWithAccessCheck(ticketId, currentUser);

    boolean isInternal = Boolean.TRUE.equals(request.isInternal());
    if (isInternal && !currentUserService.canViewInternalNotes(currentUser, ticket)) {
      throw new AccessDeniedException(
          "Hanya petugas support team terkait atau admin yang dapat menambahkan internal note");
    }

    TicketComment comment = TicketComment.builder()
        .ticket(ticket)
        .author(currentUser)
        .content(request.content().trim())
        .isInternal(isInternal)
        .build();

    return TicketCommentDto.Response.from(commentRepository.save(comment));
  }
}