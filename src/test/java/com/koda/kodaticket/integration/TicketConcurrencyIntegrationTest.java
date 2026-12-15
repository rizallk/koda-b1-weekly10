package com.koda.kodaticket.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.category.repository.CategoryRepository;
import com.koda.kodaticket.config.PostgresTestContainerConfig;
import com.koda.kodaticket.support.TestDataFactory;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.team.repository.SupportTeamMemberRepository;
import com.koda.kodaticket.team.repository.SupportTeamRepository;
import com.koda.kodaticket.ticket.dto.TicketDto;
import com.koda.kodaticket.ticket.history.repository.TicketHistoryRepository;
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
class TicketConcurrencyIntegrationTest {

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

  private User supervisor1;
  private User supervisor2;
  private User agent1;
  private User agent2;
  private Ticket sharedTicket;

  @BeforeEach
  void setUp() {
    ticketHistoryRepository.deleteAll();
    ticketRepository.deleteAll();
    supportTeamMemberRepository.deleteAll();
    categoryRepository.deleteAll();
    supportTeamRepository.deleteAll();
    userRepository.deleteAll();

    Role reqRole = roleRepository.findByName("REQUESTER").orElseThrow();
    Role supRole = roleRepository.findByName("SUPERVISOR").orElseThrow();
    Role agentRole = roleRepository.findByName("AGENT").orElseThrow();

    User requester = userRepository.save(TestDataFactory.user(null, "req.conc", "req.conc@koda.local", true, reqRole));
    supervisor1 = userRepository.save(TestDataFactory.user(null, "sup1.conc", "sup1@koda.local", true, supRole));
    supervisor2 = userRepository.save(TestDataFactory.user(null, "sup2.conc", "sup2@koda.local", true, supRole));
    agent1 = userRepository.save(TestDataFactory.user(null, "agent1.conc", "agent1@koda.local", true, agentRole));
    agent2 = userRepository.save(TestDataFactory.user(null, "agent2.conc", "agent2@koda.local", true, agentRole));

    SupportTeam team = supportTeamRepository.save(TestDataFactory.supportTeam(null, "IT Support", true));
    supportTeamMemberRepository.save(TestDataFactory.teamMember(null, team, supervisor1, true));
    supportTeamMemberRepository.save(TestDataFactory.teamMember(null, team, supervisor2, true));
    supportTeamMemberRepository.save(TestDataFactory.teamMember(null, team, agent1, true));
    supportTeamMemberRepository.save(TestDataFactory.teamMember(null, team, agent2, true));

    Category category = categoryRepository.save(TestDataFactory.category(null, "Hardware", team, true));
    sharedTicket = ticketRepository.save(
        TestDataFactory.ticket(null, "TKT-CONC-001", requester, category, team, null, Ticket.TicketStatus.OPEN));
  }

  @Test
  @DisplayName("Optimistic Locking (@Version): dua supervisor assign ticket bersamaan -> 1 sukses, 1 conflict, history konsisten")
  void twoSupervisorsAssignConcurrentlyWithSameVersion_ShouldPreventLostUpdate() throws Exception {
    Long initialVersion = sharedTicket.getVersion();
    ExecutorService executor = Executors.newFixedThreadPool(2);
    CountDownLatch readyLatch = new CountDownLatch(2);
    CountDownLatch startLatch = new CountDownLatch(1);

    Callable<Boolean> sup1Task = () -> executeAssign(supervisor1.getUsername(), agent1.getId(), initialVersion,
        readyLatch, startLatch);
    Callable<Boolean> sup2Task = () -> executeAssign(supervisor2.getUsername(), agent2.getId(), initialVersion,
        readyLatch, startLatch);

    Future<Boolean> f1 = executor.submit(sup1Task);
    Future<Boolean> f2 = executor.submit(sup2Task);

    readyLatch.await(5, TimeUnit.SECONDS);
    startLatch.countDown();

    boolean res1 = f1.get(10, TimeUnit.SECONDS);
    boolean res2 = f2.get(10, TimeUnit.SECONDS);
    executor.shutdown();

    assertThat(res1 ^ res2).isTrue();

    Ticket updated = ticketRepository.findById(sharedTicket.getId()).orElseThrow();
    assertThat(updated.getVersion()).isEqualTo(initialVersion + 1);
    assertThat(updated.getAssignee()).isNotNull();
    assertThat(ticketHistoryRepository.count()).isEqualTo(1L);
  }

  private boolean executeAssign(String supervisorUsername, Long targetAgentId, Long version,
      CountDownLatch readyLatch, CountDownLatch startLatch) throws Exception {
    SecurityContextHolder.getContext().setAuthentication(
        new UsernamePasswordAuthenticationToken(
            supervisorUsername, "N/A", List.of(new SimpleGrantedAuthority("ROLE_SUPERVISOR"))));
    readyLatch.countDown();
    startLatch.await();
    try {
      ticketService.assign(sharedTicket.getId(), new TicketDto.AssignRequest(targetAgentId, version));
      return true;
    } catch (ObjectOptimisticLockingFailureException ex) {
      return false;
    } finally {
      SecurityContextHolder.clearContext();
    }
  }
}