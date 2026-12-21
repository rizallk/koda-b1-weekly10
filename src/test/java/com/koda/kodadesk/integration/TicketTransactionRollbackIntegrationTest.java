package com.koda.kodadesk.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.koda.kodadesk.category.model.Category;
import com.koda.kodadesk.category.repository.CategoryRepository;
import com.koda.kodadesk.team.model.SupportTeam;
import com.koda.kodadesk.team.model.SupportTeamMember;
import com.koda.kodadesk.team.repository.SupportTeamMemberRepository;
import com.koda.kodadesk.team.repository.SupportTeamRepository;
import com.koda.kodadesk.ticket.history.repository.TicketHistoryRepository;
import com.koda.kodadesk.ticket.history.service.TicketHistoryService;
import com.koda.kodadesk.ticket.model.Ticket;
import com.koda.kodadesk.ticket.repository.TicketRepository;
import com.koda.kodadesk.user.model.Role;
import com.koda.kodadesk.user.model.User;
import com.koda.kodadesk.user.repository.RoleRepository;
import com.koda.kodadesk.user.repository.UserRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class TicketTransactionRollbackIntegrationTest {

    @Container
    static final PostgreSQLContainer postgres = createPostgresContainer();

    private static PostgreSQLContainer createPostgresContainer() {
        PostgreSQLContainer container = new PostgreSQLContainer("postgres:18");
        container.withDatabaseName("kodaticket_test");
        container.withUsername("postgres");
        container.withPassword("postgres");
        return container;
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SupportTeamRepository supportTeamRepository;

    @Autowired
    private SupportTeamMemberRepository memberRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private TicketHistoryRepository ticketHistoryRepository;

    @MockitoSpyBean
    private TicketHistoryService ticketHistoryService;

    private User supervisor;
    private User agent;
    private Category category;

    @BeforeEach
    void setUp() {
        TicketHistoryService historySpy = AopTestUtils.getTargetObject(ticketHistoryService);
        reset(historySpy);
        ticketHistoryRepository.deleteAll();
        ticketRepository.deleteAll();
        categoryRepository.deleteAll();
        memberRepository.deleteAll();
        supportTeamRepository.deleteAll();
        userRepository.deleteAll();

        Role requesterRole = roleRepository.findByCode(Role.RoleCode.REQUESTER).orElseThrow();
        Role supervisorRole = roleRepository.findByCode(Role.RoleCode.SUPERVISOR).orElseThrow();
        Role agentRole = roleRepository.findByCode(Role.RoleCode.AGENT).orElseThrow();

        userRepository.save(User.builder()
                .username("req.rollback")
                .fullName("req.rollback")
                .email("req.rb@koda.local")
                .passwordHash(passwordEncoder.encode("Pass123!"))
                .isActive(true)
                .roles(Set.of(requesterRole))
                .build());

        supervisor = userRepository.save(User.builder()
                .username("sup.rollback")
                .fullName("sup.rollback")
                .email("sup.rb@koda.local")
                .passwordHash(passwordEncoder.encode("Pass123!"))
                .isActive(true)
                .roles(Set.of(supervisorRole))
                .build());

        agent = userRepository.save(User.builder()
                .username("agent.rollback")
                .fullName("agent.rollback")
                .email("agent.rb@koda.local")
                .passwordHash(passwordEncoder.encode("Pass123!"))
                .isActive(true)
                .roles(Set.of(agentRole))
                .build());

        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        SupportTeam team = supportTeamRepository.save(SupportTeam.builder()
                .code("IT_SUPPORT_" + suffix)
                .name("IT Support")
                .isActive(true)
                .build());

        memberRepository.save(SupportTeamMember.builder()
                .supportTeam(team)
                .user(supervisor)
                .memberRole(SupportTeamMember.MemberRole.SUPERVISOR)
                .isActive(true)
                .build());

        memberRepository.save(SupportTeamMember.builder()
                .supportTeam(team)
                .user(agent)
                .memberRole(SupportTeamMember.MemberRole.AGENT)
                .isActive(true)
                .build());

        category = categoryRepository.save(Category.builder()
                .code("HARDWARE_" + suffix)
                .name("Hardware")
                .supportTeam(team)
                .isActive(true)
                .build());
    }

    @AfterEach
    void tearDown() {
        TicketHistoryService historySpy = AopTestUtils.getTargetObject(ticketHistoryService);
        reset(historySpy);
    }

    @Test
    void assignTicket_WhenHistoryRecordingFails_ShouldRollbackTicketAssignment() throws Exception {
        String requesterToken = loginAndGetToken("req.rollback", "Pass123!");
        String supervisorToken = loginAndGetToken("sup.rollback", "Pass123!");

        long ticketId = createTicket(requesterToken);

        TicketHistoryService historySpy = AopTestUtils.getTargetObject(ticketHistoryService);
        doThrow(new RuntimeException("Simulated audit failure"))
                .when(historySpy)
                .record(any(), any(), eq("ASSIGNED"), any(), any(), any());

        assertThatThrownBy(() -> mockMvc.perform(post("/api/v1/tickets/{id}/assign", ticketId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"assigneeId": %d, "version": 0}
                        """.formatted(agent.getId()))))
                .hasRootCauseInstanceOf(RuntimeException.class)
                .hasRootCauseMessage("Simulated audit failure");

        Ticket persisted = ticketRepository.findById(ticketId).orElseThrow();
        assertThat(persisted.getAssignee()).isNull();
        assertThat(persisted.getVersion()).isZero();
        assertThat(ticketHistoryRepository.findAllByTicketIdOrderByCreatedAtAsc(ticketId)).hasSize(1);
    }

    @Test
    void resolveTicket_WhenHistoryRecordingFails_ShouldRollbackStatusTransition() throws Exception {
        String requesterToken = loginAndGetToken("req.rollback", "Pass123!");
        String supervisorToken = loginAndGetToken("sup.rollback", "Pass123!");
        String agentToken = loginAndGetToken("agent.rollback", "Pass123!");

        long ticketId = createTicket(requesterToken);

        mockMvc.perform(post("/api/v1/tickets/{id}/assign", ticketId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"assigneeId": %d, "version": 0}
                        """.formatted(agent.getId())))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/tickets/{id}/start", ticketId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"version": 1}
                        """))
                .andExpect(status().isOk());

        TicketHistoryService historySpy = AopTestUtils.getTargetObject(ticketHistoryService);
        doThrow(new RuntimeException("Simulated audit failure"))
                .when(historySpy)
                .record(any(), any(), eq("RESOLVED"), any(), any(), any());

        assertThatThrownBy(() -> mockMvc.perform(post("/api/v1/tickets/{id}/resolve", ticketId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"resolutionSummary": "Masalah berhasil diperbaiki", "version": 2}
                        """)))
                .hasRootCauseInstanceOf(RuntimeException.class)
                .hasRootCauseMessage("Simulated audit failure");

        Ticket persisted = ticketRepository.findById(ticketId).orElseThrow();
        assertThat(persisted.getStatus()).isEqualTo(Ticket.TicketStatus.IN_PROGRESS);
        assertThat(persisted.getResolvedAt()).isNull();
        assertThat(persisted.getResolutionSummary()).isNull();
        assertThat(persisted.getVersion()).isEqualTo(2L);
    }

    private String loginAndGetToken(String usernameOrEmail, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"usernameOrEmail":"%s","password":"%s"}
                        """.formatted(usernameOrEmail, password)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    private long createTicket(String requesterToken) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/tickets")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + requesterToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "categoryId": %d,
                          "title": "Uji Rollback Transaksi",
                          "description": "Memastikan atomicity ticket dan ticket_histories",
                          "ticketType": "INCIDENT",
                          "priority": "HIGH"
                        }
                        """.formatted(category.getId())))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}