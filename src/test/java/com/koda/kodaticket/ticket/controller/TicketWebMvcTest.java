package com.koda.kodaticket.ticket.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.koda.kodaticket.config.SecurityConfig;
import com.koda.kodaticket.exception.GlobalExceptionHandler;
import com.koda.kodaticket.ticket.comment.controller.TicketCommentController;
import com.koda.kodaticket.ticket.comment.dto.TicketCommentDto;
import com.koda.kodaticket.ticket.comment.service.TicketCommentService;
import com.koda.kodaticket.ticket.service.TicketService;

@WebMvcTest(controllers = { TicketController.class, TicketCommentController.class })
@Import({ GlobalExceptionHandler.class, SecurityConfig.class })
class TicketWebMvcTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private JwtDecoder jwtDecoder;

  @MockitoBean
  private TicketService ticketService;

  @MockitoBean
  private TicketCommentService ticketCommentService;

  @Test
  @DisplayName("GET /api/v1/tickets tanpa JWT mengembalikan 401 Unauthorized")
  void getTickets_WithoutToken_ShouldReturn401() throws Exception {
    mockMvc.perform(get("/api/v1/tickets"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("POST /api/v1/tickets/{id}/assign oleh REQUESTER ditolak 403 Forbidden")
  void assignTicket_AsRequester_ShouldReturn403() throws Exception {
    mockMvc.perform(post("/api/v1/tickets/1/assign")
        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_REQUESTER")))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"assigneeId": 3, "version": 0}
            """))
        .andExpect(status().isForbidden());
  }

  @Test
  @DisplayName("POST /api/v1/tickets/{id}/assign saat terjadi OptimisticLockingFailure mengembalikan 409 Conflict ProblemDetail")
  void assignTicket_WhenOptimisticLockConflict_ShouldReturn409() throws Exception {
    when(ticketService.assign(eq(1L), any()))
        .thenThrow(new ObjectOptimisticLockingFailureException("Ticket", 1L));

    mockMvc.perform(post("/api/v1/tickets/1/assign")
        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SUPERVISOR")))
        .header("X-Correlation-ID", "corr-conflict-123")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"assigneeId": 3, "version": 0}
            """))
        .andExpect(status().isConflict())
        .andExpect(header().string("X-Correlation-ID", "corr-conflict-123"))
        .andExpect(jsonPath("$.status").value(409));
  }

  @Test
  @DisplayName("GET /api/v1/tickets/{id}/comments untuk REQUESTER hanya menampilkan public reply")
  void getComments_AsRequester_ShouldOnlyReturnPublicComments() throws Exception {
    OffsetDateTime now = OffsetDateTime.now();
    var publicReply = new TicketCommentDto.Response(
        10L, 1L, 3L, "budi.agent", "Budi Agent", "Mohon cek ulang koneksi VPN Anda", false, now, now);
    when(ticketCommentService.findByTicketId(1L)).thenReturn(List.of(publicReply));

    mockMvc.perform(get("/api/v1/tickets/1/comments")
        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_REQUESTER"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].isInternal").value(false));
  }
}