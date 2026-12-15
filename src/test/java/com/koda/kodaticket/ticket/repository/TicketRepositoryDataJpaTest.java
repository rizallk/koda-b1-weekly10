package com.koda.kodaticket.ticket.repository;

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
import org.springframework.test.context.ActiveProfiles;

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.category.repository.CategoryRepository;
import com.koda.kodaticket.config.PostgresTestContainerConfig;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.team.repository.SupportTeamRepository;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.user.model.User;
import com.koda.kodaticket.user.repository.UserRepository;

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
    team.setName("Network Team");
    team.setDescription("Infrastruktur Jaringan");
    team.setIsActive(true);
    team = supportTeamRepository.save(team);

    Category category = new Category();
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

    var page = ticketRepository.findAll(PageRequest.of(0, 10));
    // Akses properti relasi untuk memastikan tidak memicu lazy query per baris
    page.getContent().forEach(t -> {
      assertThat(t.getCategory().getName()).isEqualTo("VPN & Network");
      assertThat(t.getSupportTeam().getName()).isEqualTo("Network Team");
      assertThat(t.getRequester().getUsername()).isEqualTo("req.jpa");
    });

    long executedQueries = statistics.getPrepareStatementCount();
    // Maksimal 2 query (1 select join + 1 count query), bukan 1 + 3N query
    assertThat(executedQueries).isLessThanOrEqualTo(2L);
  }
}