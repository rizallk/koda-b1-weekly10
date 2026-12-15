package com.koda.kodaticket.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.category.repository.CategoryRepository;
import com.koda.kodaticket.config.PostgresTestContainerConfig;
import com.koda.kodaticket.support.TestDataFactory;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.team.repository.SupportTeamMemberRepository;
import com.koda.kodaticket.team.repository.SupportTeamRepository;
import com.koda.kodaticket.ticket.dto.TicketDto;
import com.koda.kodaticket.ticket.history.repository.TicketHistoryRepository;
import com.koda.kodaticket.ticket.history.service.TicketHistoryService;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.ticket.repository.TicketRepository;
import com.koda.kodaticket.ticket.service.TicketService;
import com.koda.kodaticket.user.model.Role;
import com.koda.kodaticket.user.model.User;
import com.koda.kodaticket.user.repository.RoleRepository;
import com.koda.kodaticket.user.repository.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestContainerConfig.class)
class TicketTransactionIntegrationTest {

  @Autowired
  private TicketService ticketService;
  @Autowired
  private TicketRepository ticketRepository;
  @Autowired
  private TicketHistoryRepository ticketHistoryRepository;
  @Autowired
  private UserRepository userRepository;
  @Autowired
  private RoleRepository roleRepository;
  @Autowired
  private SupportTeamRepository supportTeamRepository;
  @Autowired
  private SupportTeamMemberRepository supportTeamMemberRepository;
  @Autowired
  private CategoryRepository categoryRepository;

  @MockitoSpyBean
  private TicketHistoryService ticketHistoryService;

  private User supervisor;
  private User agent;
  private Ticket ticket;

  @BeforeEach
  void setUp() {
    reset(ticketHistoryService);
    ticketHistoryRepository.deleteAll();
    ticketRepository.deleteAll();
    supportTeamMemberRepository.deleteAll();
    categoryRepository.deleteAll();
    supportTeamRepository.deleteAll();
    userRepository.deleteAll();

    Role reqRole = roleRepository.findByName("REQUESTER").orElseThrow();
    Role supRole = roleRepository.findByName("SUPERVISOR").orElseThrow();
    Role agentRole = roleRepository.findByName("AGENT").orElseThrow();

    User requester = userRepository.save(TestDataFactory.user(null, "req.tx", "req.tx@koda.local", true, reqRole));
    supervisor = userRepository.save(TestDataFactory.user(null, "sup.tx", "sup.tx@koda.local", true, supRole));
    agent = userRepository.save(TestDataFactory.user(null, "agent.tx", "agent.tx@koda.local", true, agentRole));

    SupportTeam team = supportTeamRepository.save(TestDataFactory.supportTeam(null, "IT Support", true));
    supportTeamMemberRepository.save(TestDataFactory.teamMember(null, team, supervisor, true));
    supportTeamMemberRepository.save(TestDataFactory.teamMember(null, team, agent, true));

    Category category = categoryRepository.save(TestDataFactory.category(null, "Hardware", team, true));
    ticket = ticketRepository.save(
        TestDataFactory.ticket(null, "TKT-TX-001", requester, category, team, null, Ticket.TicketStatus.OPEN));
  }

  @Test
  @DisplayName("Rollback @Transactional: jika pencatatan TicketHistory gagal, assignment ticket ikut di-rollback")
  void assignTicket_WhenHistoryFails_ShouldRollbackTicketUpdate() {
    doThrow(new RuntimeException("Database error saat insert ticket_histories"))
        .when(ticketHistoryService).recordAssignment(any(), any(), any(), any());

    SecurityContextHolder.getContext().setAuthentication(
        new UsernamePasswordAuthenticationToken(
            supervisor.getUsername(), "N/A", List.of(new SimpleGrantedAuthority("ROLE_SUPERVISOR"))));

    try {
      assertThatThrownBy(
          () -> ticketService.assign(ticket.getId(), new TicketDto.AssignRequest(agent.getId(), ticket.getVersion())))
          .isInstanceOf(RuntimeException.class);
    } finally {
      SecurityContextHolder.clearContext();
    }

    Ticket afterRollback = ticketRepository.findById(ticket.getId()).orElseThrow();
    assertThat(afterRollback.getAssignee()).isNull();
    assertThat(ticketHistoryRepository.count()).isZero();
  }
}