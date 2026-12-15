package com.koda.kodaticket.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.support.TestDataFactory;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.ticket.repository.TicketRepository;
import com.koda.kodaticket.user.model.Role;
import com.koda.kodaticket.user.model.User;
import com.koda.kodaticket.user.service.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class TicketExportServiceTest {

  @Mock
  private TicketRepository ticketRepository;
  @Mock
  private CurrentUserService currentUserService;

  @InjectMocks
  private TicketExportService ticketExportService;

  @Test
  @DisplayName("CSV Export: menetralkan payload CSV Formula Injection (=, +, -, @) dengan awalan petik tunggal")
  @SuppressWarnings("unchecked")
  void exportCsv_ShouldSanitizeFormulaInjectionPayloads() {
    Role reqRole = TestDataFactory.role(1L, "REQUESTER");
    User requester = TestDataFactory.user(1L, "rizal.req", "req@koda.local", true, reqRole);
    SupportTeam team = TestDataFactory.supportTeam(10L, "IT Support", true);
    Category category = TestDataFactory.category(100L, "Hardware", team, true);

    Ticket maliciousTitleTicket = TestDataFactory.ticket(
        1L, "TKT-901", requester, category, team, null, Ticket.TicketStatus.OPEN);
    maliciousTitleTicket.setTitle("=cmd|' /C calc'!A0");
    maliciousTitleTicket.setDescription("+SUM(A1:A10)");

    when(currentUserService.getCurrentUser()).thenReturn(requester);
    when(ticketRepository.findAll(any(Specification.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(maliciousTitleTicket)));

    byte[] csvBytes = ticketExportService.exportTicketsCsv(null);
    String csvContent = new String(csvBytes, StandardCharsets.UTF_8);

    assertThat(csvContent).doesNotContain(",=cmd|");
    assertThat(csvContent).contains("'=cmd|' /C calc'!A0");
  }
}