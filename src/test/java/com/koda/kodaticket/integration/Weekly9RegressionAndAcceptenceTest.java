package com.koda.kodaticket.integration;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.category.repository.CategoryRepository;
import com.koda.kodaticket.config.PostgresTestContainerConfig;
import com.koda.kodaticket.support.AuthTestSupport;
import com.koda.kodaticket.support.TestDataFactory;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.team.repository.SupportTeamMemberRepository;
import com.koda.kodaticket.team.repository.SupportTeamRepository;
import com.koda.kodaticket.ticket.history.repository.TicketHistoryRepository;
import com.koda.kodaticket.ticket.repository.TicketRepository;
import com.koda.kodaticket.user.model.Role;
import com.koda.kodaticket.user.model.User;
import com.koda.kodaticket.user.repository.RoleRepository;
import com.koda.kodaticket.user.repository.UserRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestContainerConfig.class)
@Transactional
class Weekly9RegressionAndAcceptanceTest {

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
    private SupportTeamMemberRepository supportTeamMemberRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private TicketRepository ticketRepository;
    @Autowired
    private TicketHistoryRepository ticketHistoryRepository;

    private Category hardwareCategory;
    private User itAgent;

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

        saveUserWithPassword("req.satu", "req1@koda.local", reqRole);
        saveUserWithPassword("req.dua", "req2@koda.local", reqRole);
        User itSupervisor = saveUserWithPassword("sup.it", "sup.it@koda.local", supRole);
        User hrSupervisor = saveUserWithPassword("sup.hr", "sup.hr@koda.local", supRole);
        itAgent = saveUserWithPassword("agent.it", "agent.it@koda.local", agentRole);

        SupportTeam itSupport = supportTeamRepository.save(TestDataFactory.supportTeam(null, "IT Support", true));
        SupportTeam hrSupport = supportTeamRepository.save(TestDataFactory.supportTeam(null, "HR Support", true));

        supportTeamMemberRepository.save(TestDataFactory.teamMember(null, itSupport, itSupervisor, true));
        supportTeamMemberRepository.save(TestDataFactory.teamMember(null, itSupport, itAgent, true));
        supportTeamMemberRepository.save(TestDataFactory.teamMember(null, hrSupport, hrSupervisor, true));

        hardwareCategory = categoryRepository.save(TestDataFactory.category(null, "Hardware", itSupport, true));
    }

    @Test
    @DisplayName("Acceptance Scenarios 1-6: End-to-End Flow, Isolasi Tim, Attachment Security, dan Scoped CSV Export")
    void fullEndToEndAcceptanceFlow() throws Exception {
        String req1Token = AuthTestSupport.loginAndGetToken(mockMvc, objectMapper, "req.satu", "Pass123!");
        String req2Token = AuthTestSupport.loginAndGetToken(mockMvc, objectMapper, "req.dua", "Pass123!");
        String itSupToken = AuthTestSupport.loginAndGetToken(mockMvc, objectMapper, "sup.it", "Pass123!");
        String hrSupToken = AuthTestSupport.loginAndGetToken(mockMvc, objectMapper, "sup.hr", "Pass123!");
        String itAgentToken = AuthTestSupport.loginAndGetToken(mockMvc, objectMapper, "agent.it", "Pass123!");

        // Scenario 1: Requester 1 membuat ticket Hardware -> otomatis masuk IT Support,
        // status OPEN
        String createResponse = mockMvc.perform(post("/api/v1/tickets")
                .header("Authorization", AuthTestSupport.bearer(req1Token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "title": "Keyboard Laptop Macet",
                          "description": "Tombol enter tidak merespons",
                          "categoryId": %d,
                          "type": "INCIDENT",
                          "priority": "HIGH"
                        }
                        """.formatted(hardwareCategory.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.supportTeamName").value("IT Support"))
                .andReturn().getResponse().getContentAsString();

        JsonNode createdTicket = objectMapper.readTree(createResponse);
        long ticketId = createdTicket.get("id").asLong();
        String ticketNumber = createdTicket.get("ticketNumber").asText();

        // Upload attachment valid (.txt) oleh Requester 1
        MockMultipartFile validLog = new MockMultipartFile(
                "file", "diagnostic.txt", "text/plain", "Keyboard diagnostic log OK".getBytes(StandardCharsets.UTF_8));
        String uploadResponse = mockMvc.perform(multipart("/api/v1/tickets/{id}/attachments", ticketId)
                .file(validLog)
                .header("Authorization", AuthTestSupport.bearer(req1Token)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long attachmentId = objectMapper.readTree(uploadResponse).get("id").asLong();

        // Scenario 2: Supervisor HR ditolak menugaskan ticket milik IT Support
        // (403/404)
        mockMvc.perform(post("/api/v1/tickets/{id}/assign", ticketId)
                .header("Authorization", AuthTestSupport.bearer(hrSupToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"assigneeId": %d, "version": 0}
                        """.formatted(itAgent.getId())))
                .andExpect(status().isForbidden());

        // Supervisor IT Support berhasil menugaskan IT Agent
        mockMvc.perform(post("/api/v1/tickets/{id}/assign", ticketId)
                .header("Authorization", AuthTestSupport.bearer(itSupToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"assigneeId": %d, "version": 0}
                        """.formatted(itAgent.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"));

        // Scenario 3: Agent Start Working -> Public Reply -> Internal Note -> Resolve
        mockMvc.perform(post("/api/v1/tickets/{id}/start", ticketId)
                .header("Authorization", AuthTestSupport.bearer(itAgentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(post("/api/v1/tickets/{id}/comments", ticketId)
                .header("Authorization", AuthTestSupport.bearer(itAgentToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"content": "Internal check: flex cable longgar", "internal": true}
                        """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/tickets/{id}/resolve", ticketId)
                .header("Authorization", AuthTestSupport.bearer(itAgentToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"resolutionSummary": "Kabel fleksibel keyboard sudah diperbaiki"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // Scenario 4 & 6: Requester 2 tidak boleh mengakses ticket, lampiran, atau
        // melihatnya di CSV Export
        mockMvc.perform(get("/api/v1/tickets/{id}/attachments/{attId}/download", ticketId, attachmentId)
                .header("Authorization", AuthTestSupport.bearer(req2Token)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/reports/tickets/export")
                .header("Authorization", AuthTestSupport.bearer(req2Token)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(ticketNumber))));

        // Requester 1 mengonfirmasi penyelesaian (RESOLVED -> CLOSED)
        mockMvc.perform(post("/api/v1/tickets/{id}/confirm", ticketId)
                .header("Authorization", AuthTestSupport.bearer(req1Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    private User saveUserWithPassword(String username, String email, Role role) {
        User user = TestDataFactory.user(null, username, email, true, role);
        user.setPasswordHash(passwordEncoder.encode("Pass123!"));
        return userRepository.save(user);
    }
}