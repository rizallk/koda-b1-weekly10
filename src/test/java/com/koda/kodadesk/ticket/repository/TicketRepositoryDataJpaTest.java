package com.koda.kodadesk.ticket.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;

import com.koda.kodadesk.category.model.Category;
import com.koda.kodadesk.category.repository.CategoryRepository;
import com.koda.kodadesk.config.PostgresTestContainerConfig;
import com.koda.kodadesk.team.model.SupportTeam;
import com.koda.kodadesk.team.repository.SupportTeamRepository;
import com.koda.kodadesk.ticket.model.Ticket;
import com.koda.kodadesk.user.model.User;
import com.koda.kodadesk.user.repository.UserRepository;

import jakarta.persistence.EntityManagerFactory;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestContainerConfig.class)
class TicketRepositoryDataJpaTest {

  @Autowired
  private TicketRepository ticketRepository;
  @Autowired
  private UserRepository userRepository;
  @Autowired
  private SupportTeamRepository supportTeamRepository;
  @Autowired
  private CategoryRepository categoryRepository;
  @Autowired
  private EntityManagerFactory entityManagerFactory;

  private Statistics statistics;

  @BeforeEach
  void setUp() {
    statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);

    User requester = new User();
    requester.setUsername("req.jpa");
    requester.setEmail("req.jpa@koda.local");
    requester.setPasswordHash("hashed");
    requester.setFullName("Requester JPA");
    requester.setIsActive(true);
    requester = userRepository.save(requester);

    SupportTeam team = new SupportTeam();
    team.setCode("NETWORK_TEAM_JPA");
    team.setName("Network Team");
    team.setDescription("Infrastruktur Jaringan");
    team.setIsActive(true);
    team = supportTeamRepository.save(team);

    Category category = new Category();
    category.setCode("VPN_NETWORK_JPA");
    category.setName("VPN & Network");
    category.setSupportTeam(team);
    category.setIsActive(true);
    category = categoryRepository.save(category);

    for (int i = 1; i <= 5; i++) {
      Ticket t = new Ticket();
      t.setTicketNumber("TKT-JPA-000" + i);
      t.setTitle("Gangguan VPN #" + i);
      t.setDescription("Timeout saat koneksi");
      t.setRequester(requester);
      t.setCategory(category);
      t.setSupportTeam(team);
      t.setTicketType(Ticket.TicketType.INCIDENT);
      t.setPriority(Ticket.TicketPriority.HIGH);
      t.setStatus(i % 2 == 0 ? Ticket.TicketStatus.IN_PROGRESS : Ticket.TicketStatus.OPEN);
      ticketRepository.save(t);
    }
    ticketRepository.flush();
  }

  @Test
  @DisplayName("Query daftar ticket memakai Fetch Join / EntityGraph / Projection tanpa N+1 query")
  void findAllWithRelations_ShouldNotTriggerNPlusOneQueries() {
    statistics.clear();

    var page = ticketRepository.findAll((Specification<Ticket>) null, PageRequest.of(0, 10));
    page.getContent().forEach(t -> {
      assertThat(t.getCategory().getName()).isEqualTo("VPN & Network");
      assertThat(t.getSupportTeam().getName()).isEqualTo("Network Team");
      assertThat(t.getRequester().getUsername()).isEqualTo("req.jpa");
    });

    long executedQueries = statistics.getPrepareStatementCount();
    assertThat(executedQueries).isLessThanOrEqualTo(2L);
  }

  @Test
  @DisplayName("Query export ticket (Specification + Sort) memakai EntityGraph tanpa N+1 query")
  void findAllWithSortAndRelations_ShouldNotTriggerNPlusOneQueries() {
    statistics.clear();

    Specification<Ticket> unrestrictedSpec = (root, query, cb) -> cb.conjunction();
    var list = ticketRepository.findAll(unrestrictedSpec, Sort.by(Sort.Direction.DESC, Ticket::getCreatedAt));
    assertThat(list).hasSize(5);
    list.forEach(t -> {
      assertThat(t.getCategory().getName()).isEqualTo("VPN & Network");
      assertThat(t.getSupportTeam().getName()).isEqualTo("Network Team");
      assertThat(t.getRequester().getUsername()).isEqualTo("req.jpa");
    });

    long executedQueries = statistics.getPrepareStatementCount();
    assertThat(executedQueries).isEqualTo(1L);
  }
}