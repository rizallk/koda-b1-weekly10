package com.koda.kodaticket.ticket.comment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.support.TestDataFactory;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.ticket.comment.dto.TicketCommentDto;
import com.koda.kodaticket.ticket.comment.model.TicketComment;
import com.koda.kodaticket.ticket.comment.repository.TicketCommentRepository;
import com.koda.kodaticket.ticket.comment.service.TicketCommentService;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.ticket.service.TicketService;
import com.koda.kodaticket.user.model.Role;
import com.koda.kodaticket.user.model.User;
import com.koda.kodaticket.user.service.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class TicketCommentServiceTest {

  @Mock
  private TicketCommentRepository commentRepository;
  @Mock
  private TicketService ticketService;
  @Mock
  private CurrentUserService currentUserService;

  @InjectMocks
  private TicketCommentService ticketCommentService;

  private User requester;
  private User teamAgent;
  private Ticket ticket;

  @BeforeEach
  void setUp() {
    Role reqRole = TestDataFactory.role(1L, "REQUESTER");
    Role agentRole = TestDataFactory.role(2L, "AGENT");

    requester = TestDataFactory.user(1L, "rizal.req", "req@koda.local", true, reqRole);
    teamAgent = TestDataFactory.user(3L, "budi.agent", "agent@koda.local", true, agentRole);
    SupportTeam team = TestDataFactory.supportTeam(10L, "IT Support", true);
    Category category = TestDataFactory.category(100L, "Hardware", team, true);
    ticket = TestDataFactory.ticket(50L, "TKT-001", requester, category, team, teamAgent,
        Ticket.TicketStatus.IN_PROGRESS);
  }

  @Test
  @DisplayName("Add Internal Note: ditolak dengan AccessDeniedException jika dibuat oleh REQUESTER")
  void addComment_InternalNoteByRequester_ShouldThrowAccessDenied() {
    when(currentUserService.getCurrentUser()).thenReturn(requester);
    when(ticketService.getTicketWithAccessCheck(50L, requester)).thenReturn(ticket);
    when(currentUserService.canViewInternalNotes(requester, ticket)).thenReturn(false);

    var request = new TicketCommentDto.CreateRequest("Catatan internal rahasia", true);

    assertThatThrownBy(() -> ticketCommentService.create(50L, request))
        .isInstanceOf(AccessDeniedException.class);
    verify(commentRepository, never()).save(any());
  }

  @Test
  @DisplayName("Add Internal Note: diizinkan untuk AGENT anggota support team terkait")
  void addComment_InternalNoteByAuthorizedTeamAgent_ShouldSucceed() {
    when(currentUserService.getCurrentUser()).thenReturn(teamAgent);
    when(ticketService.getTicketWithAccessCheck(50L, teamAgent)).thenReturn(ticket);
    when(currentUserService.canViewInternalNotes(teamAgent, ticket)).thenReturn(true);
    when(commentRepository.save(any(TicketComment.class))).thenAnswer(inv -> {
      TicketComment c = inv.getArgument(0);
      c.setId(99L);
      return c;
    });

    var request = new TicketCommentDto.CreateRequest("Root cause: RAM slot B rusak", true);
    var response = ticketCommentService.create(50L, request);

    assertThat(response.isInternal()).isTrue();
  }

  @Test
  @DisplayName("Get Comments: REQUESTER hanya melihat public reply dan tidak melihat internal note")
  void getComments_AsRequester_ShouldExcludeInternalNotes() {
    TicketComment publicComment = TestDataFactory.comment(1L, ticket, teamAgent, "Sudah kami cek", false);

    when(currentUserService.getCurrentUser()).thenReturn(requester);
    when(ticketService.getTicketWithAccessCheck(50L, requester)).thenReturn(ticket);
    when(currentUserService.canViewInternalNotes(requester, ticket)).thenReturn(false);
    when(commentRepository.findAllByTicketIdAndIsInternalFalseOrderByCreatedAtAsc(50L))
        .thenReturn(List.of(publicComment));

    var visibleComments = ticketCommentService.findByTicketId(50L);

    assertThat(visibleComments)
        .hasSize(1)
        .extracting(TicketCommentDto.Response::isInternal)
        .containsExactly(false);
  }
}