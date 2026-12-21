package com.koda.kodadesk.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodadesk.category.model.Category;
import com.koda.kodadesk.category.repository.CategoryRepository;
import com.koda.kodadesk.config.PostgresTestContainerConfig;
import com.koda.kodadesk.support.AuthTestSupport;
import com.koda.kodadesk.support.TestDataFactory;
import com.koda.kodadesk.team.model.SupportTeam;
import com.koda.kodadesk.team.repository.SupportTeamMemberRepository;
import com.koda.kodadesk.team.repository.SupportTeamRepository;
import com.koda.kodadesk.ticket.attachment.repository.AttachmentRepository;
import com.koda.kodadesk.ticket.comment.repository.TicketCommentRepository;
import com.koda.kodadesk.ticket.history.repository.TicketHistoryRepository;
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
@Import(PostgresTestContainerConfig.class)
@Transactional
class Weekly9RegressionAndAcceptanceTest {

	private static final byte[] MINIMAL_VALID_PNG = new byte[] {
			(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
			0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
			0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
			0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, (byte) 0xC4, (byte) 0x89,
			0x00, 0x00, 0x00, 0x0A, 0x49, 0x44, 0x41, 0x54,
			0x78, (byte) 0x9C, 0x63, 0x00, 0x01, 0x00, 0x00, 0x05, 0x00, 0x01,
			0x0D, 0x0A, 0x2D, (byte) 0xB4,
			0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44,
			(byte) 0xAE, 0x42, 0x60, (byte) 0x82
	};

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
	private TicketCommentRepository ticketCommentRepository;
	@Autowired
	private AttachmentRepository attachmentRepository;
	@Autowired
	private TicketHistoryRepository ticketHistoryRepository;

	private Category hardwareCategory;
	private User itSupervisor;
	private User itAgent;

	@BeforeEach
	void setUp() {
		attachmentRepository.deleteAll();
		ticketCommentRepository.deleteAll();
		ticketHistoryRepository.deleteAll();
		ticketRepository.deleteAll();
		supportTeamMemberRepository.deleteAll();
		categoryRepository.deleteAll();
		supportTeamRepository.deleteAll();
		userRepository.deleteAll();

		Role reqRole = roleRepository.findByCode(Role.RoleCode.REQUESTER).orElseThrow();
		Role supRole = roleRepository.findByCode(Role.RoleCode.SUPERVISOR).orElseThrow();
		Role agentRole = roleRepository.findByCode(Role.RoleCode.AGENT).orElseThrow();

		saveUserWithPassword("req.satu", "req1@koda.local", reqRole);
		saveUserWithPassword("req.dua", "req2@koda.local", reqRole);
		itSupervisor = saveUserWithPassword("sup.it", "sup.it@koda.local", supRole);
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
	@DisplayName("Acceptance Scenarios 1-6 & Regresi Weekly 9: Lifecycle, Internal Visibility, Attachment Security, Error Handling, CSV Isolation")
	void fullEndToEndAcceptanceFlow() throws Exception {
		String req1Token = AuthTestSupport.loginAndGetToken(mockMvc, objectMapper, "req.satu", "Pass123!");
		String req2Token = AuthTestSupport.loginAndGetToken(mockMvc, objectMapper, "req.dua", "Pass123!");
		String itSupToken = AuthTestSupport.loginAndGetToken(mockMvc, objectMapper, "sup.it", "Pass123!");
		String hrSupToken = AuthTestSupport.loginAndGetToken(mockMvc, objectMapper, "sup.hr", "Pass123!");
		String itAgentToken = AuthTestSupport.loginAndGetToken(mockMvc, objectMapper, "agent.it", "Pass123!");

		// Scenario 1: Requester 1 membuat ticket Hardware -> auto-route ke IT Support,
		// status OPEN, assignee null
		String createResponse = mockMvc.perform(post("/api/v1/tickets")
				.header("Authorization", AuthTestSupport.bearer(req1Token))
				.header("X-Correlation-ID", "corr-e2e-001")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "categoryId": %d,
						  "title": "Keyboard Laptop Macet",
						  "description": "Tombol enter tidak merespons",
						  "ticketType": "INCIDENT",
						  "priority": "HIGH"
						}
						""".formatted(hardwareCategory.getId())))
				.andExpect(status().isCreated())
				.andExpect(header().string("X-Correlation-ID", "corr-e2e-001"))
				.andExpect(jsonPath("$.status").value("OPEN"))
				.andExpect(jsonPath("$.version").value(0))
				.andExpect(jsonPath("$.assignee").value(nullValue()))
				.andExpect(jsonPath("$.supportTeam.name").value("IT Support"))
				.andReturn().getResponse().getContentAsString();

		JsonNode createdTicket = objectMapper.readTree(createResponse);
		long ticketId = createdTicket.get("id").asLong();
		String ticketNumber = createdTicket.get("ticketNumber").asText();
		assertThat(ticketNumber).isNotBlank();

		// Regresi error handling: ticket tidak ditemukan -> 404 ProblemDetail
		mockMvc.perform(get("/api/v1/tickets/{id}", 999_999L)
				.header("Authorization", AuthTestSupport.bearer(req1Token)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));

		// Regresi secure file upload: tolak .exe dan spoofed .png -> 415 Unsupported
		// Media Type
		MockMultipartFile exeFile = new MockMultipartFile(
				"file", "payload.exe", "application/octet-stream", new byte[] { 0x4D, 0x5A });
		mockMvc.perform(multipart("/api/v1/tickets/{id}/attachments", ticketId)
				.file(exeFile)
				.header("Authorization", AuthTestSupport.bearer(req1Token)))
				.andExpect(status().isUnsupportedMediaType());

		MockMultipartFile spoofedPng = new MockMultipartFile(
				"file", "palsu.png", "image/png", "bukan file png asli".getBytes(StandardCharsets.UTF_8));
		mockMvc.perform(multipart("/api/v1/tickets/{id}/attachments", ticketId)
				.file(spoofedPng)
				.header("Authorization", AuthTestSupport.bearer(req1Token)))
				.andExpect(status().isUnsupportedMediaType());

		// Upload attachment valid (.png) oleh Requester 1
		MockMultipartFile validScreenshot = new MockMultipartFile(
				"file", "screenshot.png", "image/png", MINIMAL_VALID_PNG);
		String uploadResponse = mockMvc.perform(multipart("/api/v1/tickets/{id}/attachments", ticketId)
				.file(validScreenshot)
				.header("Authorization", AuthTestSupport.bearer(req1Token)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		long publicAttachmentId = objectMapper.readTree(uploadResponse).get("id").asLong();

		// Ownership, scoped filtering, dan status summary
		mockMvc.perform(get("/api/v1/tickets/{id}", ticketId)
				.header("Authorization", AuthTestSupport.bearer(req2Token)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/v1/tickets")
				.param("status", "OPEN")
				.param("priority", "HIGH")
				.header("Authorization", AuthTestSupport.bearer(req2Token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(0));

		mockMvc.perform(get("/api/v1/tickets/summary")
				.header("Authorization", AuthTestSupport.bearer(req1Token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalTickets").value(1))
				.andExpect(jsonPath("$.countsByStatus.OPEN").value(1));

		mockMvc.perform(get("/api/v1/tickets/summary")
				.header("Authorization", AuthTestSupport.bearer(req2Token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalTickets").value(0));

		// Scenario 2: Supervisor HR ditolak menugaskan ticket milik IT Support
		mockMvc.perform(post("/api/v1/tickets/{id}/assign", ticketId)
				.header("Authorization", AuthTestSupport.bearer(hrSupToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"assigneeId": %d, "version": 0}
						""".formatted(itAgent.getId())))
				.andExpect(status().isForbidden());

		// Invalid assign: supervisor (bukan AGENT) tidak boleh ditugaskan -> 400 Bad
		// Request
		mockMvc.perform(post("/api/v1/tickets/{id}/assign", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itSupToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"assigneeId": %d, "version": 0}
						""".formatted(itSupervisor.getId())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));

		// Supervisor IT Support berhasil menugaskan IT Agent (version 0 -> 1)
		mockMvc.perform(post("/api/v1/tickets/{id}/assign", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itSupToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"assigneeId": %d, "version": 0}
						""".formatted(itAgent.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("OPEN"))
				.andExpect(jsonPath("$.version").value(1))
				.andExpect(jsonPath("$.assignee.username").value("agent.it"));

		// Optimistic locking conflict dengan version stale (0) -> 409 Conflict
		mockMvc.perform(post("/api/v1/tickets/{id}/assign", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itSupToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"assigneeId": %d, "version": 0}
						""".formatted(itAgent.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409));

		// Invalid transition: resolve langsung dari OPEN -> 400 Bad Request
		mockMvc.perform(post("/api/v1/tickets/{id}/resolve", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itAgentToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"resolutionSummary": "Langsung resolve tanpa start", "version": 1}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));

		// Scenario 3: Start Working (1 -> 2), Public Reply, Internal Note, Internal
		// Attachment
		mockMvc.perform(post("/api/v1/tickets/{id}/start", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itAgentToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"version": 1}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("IN_PROGRESS"))
				.andExpect(jsonPath("$.version").value(2));

		mockMvc.perform(post("/api/v1/tickets/{id}/comments", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itAgentToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"content": "Sedang kami lakukan pengecekan fisik keyboard", "isInternal": false}
						"""))
				.andExpect(status().isCreated());

		// Requester ditolak membuat internal note
		mockMvc.perform(post("/api/v1/tickets/{id}/comments", ticketId)
				.header("Authorization", AuthTestSupport.bearer(req1Token))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"content": "Tidak boleh membuat internal note", "isInternal": true}
						"""))
				.andExpect(status().isForbidden());

		String internalCommentResponse = mockMvc.perform(post("/api/v1/tickets/{id}/comments", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itAgentToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"content": "Internal check: flex cable longgar", "isInternal": true}
						"""))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		long internalCommentId = objectMapper.readTree(internalCommentResponse).get("id").asLong();

		// Verifikasi visibilitas komentar: requester hanya melihat komentar publik,
		// agent melihat keduanya
		mockMvc.perform(get("/api/v1/tickets/{id}/comments", ticketId)
				.header("Authorization", AuthTestSupport.bearer(req1Token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].isInternal").value(false))
				.andExpect(content().string(not(containsString("Internal check: flex cable longgar"))));

		mockMvc.perform(get("/api/v1/tickets/{id}/comments", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itAgentToken)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));

		// Upload attachment pada internal note -> tersembunyi & ditolak untuk requester
		MockMultipartFile internalFile = new MockMultipartFile(
				"file", "internal-diag.png", "image/png", MINIMAL_VALID_PNG);
		String internalUploadResponse = mockMvc.perform(multipart("/api/v1/tickets/{id}/attachments", ticketId)
				.file(internalFile)
				.param("commentId", String.valueOf(internalCommentId))
				.header("Authorization", AuthTestSupport.bearer(itAgentToken)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		long internalAttachmentId = objectMapper.readTree(internalUploadResponse).get("id").asLong();

		mockMvc.perform(get("/api/v1/tickets/{id}/attachments", ticketId)
				.header("Authorization", AuthTestSupport.bearer(req1Token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));

		mockMvc.perform(get("/api/v1/tickets/{id}/attachments/{attId}/download", ticketId, internalAttachmentId)
				.header("Authorization", AuthTestSupport.bearer(req1Token)))
				.andExpect(status().isForbidden());

		// Hold (2 -> 3)
		mockMvc.perform(post("/api/v1/tickets/{id}/hold", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itAgentToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"pendingReason": "Menunggu konfirmasi jadwal penggantian unit", "version": 2}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.version").value(3));

		// Invalid transition: PENDING tidak boleh dibatalkan -> 400 Bad Request
		mockMvc.perform(post("/api/v1/tickets/{id}/cancel", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itSupToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"cancellationReason": "Tidak boleh cancel saat PENDING", "version": 3}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));

		mockMvc.perform(get("/api/v1/tickets/{id}", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itSupToken)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.version").value(3));

		// Continue (3 -> 4) dan Resolve (4 -> 5)
		mockMvc.perform(post("/api/v1/tickets/{id}/continue", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itAgentToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"version": 3}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("IN_PROGRESS"))
				.andExpect(jsonPath("$.version").value(4));

		mockMvc.perform(post("/api/v1/tickets/{id}/resolve", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itAgentToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"resolutionSummary": "Kabel fleksibel keyboard sudah diperbaiki", "version": 4}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RESOLVED"))
				.andExpect(jsonPath("$.version").value(5))
				.andExpect(jsonPath("$.resolvedAt").value(notNullValue()))
				.andExpect(jsonPath("$.closedAt").value(nullValue()));

		// Scenario 4: Reopen (5 -> 6), Resolve ulang (6 -> 7), dan proteksi download
		// attachment
		mockMvc.perform(post("/api/v1/tickets/{id}/reopen", ticketId)
				.header("Authorization", AuthTestSupport.bearer(req1Token))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"reason": "Masalah kembali muncul setelah diuji ulang", "version": 5}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("IN_PROGRESS"))
				.andExpect(jsonPath("$.version").value(6))
				.andExpect(jsonPath("$.resolvedAt").value(nullValue()))
				.andExpect(jsonPath("$.resolutionSummary").value(nullValue()));

		mockMvc.perform(post("/api/v1/tickets/{id}/resolve", ticketId)
				.header("Authorization", AuthTestSupport.bearer(itAgentToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"resolutionSummary": "Socket keyboard dikunci ulang dan diuji normal", "version": 6}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RESOLVED"))
				.andExpect(jsonPath("$.version").value(7))
				.andExpect(jsonPath("$.resolvedAt").value(notNullValue()));

		mockMvc.perform(get("/api/v1/tickets/{id}/attachments/{attId}/download", ticketId, publicAttachmentId)
				.header("Authorization", AuthTestSupport.bearer(req2Token)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/v1/tickets/{id}/attachments/{attId}/download", ticketId, publicAttachmentId)
				.header("Authorization", AuthTestSupport.bearer(req1Token)))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment")))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("screenshot.png")))
				.andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG));

		// Scenario 6: CSV Export tidak membocorkan tiket di luar scope akses
		mockMvc.perform(get("/api/v1/tickets/export/csv")
				.header("Authorization", AuthTestSupport.bearer(req2Token)))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/csv"))
				.andExpect(content().string(not(containsString(ticketNumber))));

		mockMvc.perform(get("/api/v1/tickets/export/csv")
				.header("Authorization", AuthTestSupport.bearer(req1Token)))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/csv"))
				.andExpect(content().string(containsString(ticketNumber)));

		// Confirm Resolution (7 -> 8)
		mockMvc.perform(post("/api/v1/tickets/{id}/confirm", ticketId)
				.header("Authorization", AuthTestSupport.bearer(req1Token))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"version": 7}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CLOSED"))
				.andExpect(jsonPath("$.version").value(8))
				.andExpect(jsonPath("$.resolvedAt").value(notNullValue()))
				.andExpect(jsonPath("$.closedAt").value(notNullValue()));

		// Verifikasi audit trail lengkap termasuk oldValues saat REOPENED
		String historiesResponse = mockMvc.perform(get("/api/v1/tickets/{id}/histories", ticketId)
				.header("Authorization", AuthTestSupport.bearer(req1Token)))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();

		JsonNode histories = objectMapper.readTree(historiesResponse);
		List<String> actions = StreamSupport.stream(histories.spliterator(), false)
				.map(node -> node.get("action").asText())
				.toList();

		assertThat(actions).containsExactlyInAnyOrder(
				"CREATED", "ASSIGNED", "STARTED", "HELD", "RESUMED", "RESOLVED", "REOPENED", "RESOLVED", "CLOSED");

		JsonNode reopenedEntry = StreamSupport.stream(histories.spliterator(), false)
				.filter(node -> "REOPENED".equals(node.get("action").asText()))
				.findFirst()
				.orElseThrow();
		assertThat(reopenedEntry.get("oldValues").get("resolutionSummary").asText())
				.isEqualTo("Kabel fleksibel keyboard sudah diperbaiki");
	}

	@Test
	@DisplayName("Regresi Weekly 9: CSV Export menetralkan payload Formula Injection (=, +, -, @)")
	void csvExport_ShouldNeutralizeFormulaInjectionPayloads() throws Exception {
		String req1Token = AuthTestSupport.loginAndGetToken(mockMvc, objectMapper, "req.satu", "Pass123!");

		mockMvc.perform(post("/api/v1/tickets")
				.header("Authorization", AuthTestSupport.bearer(req1Token))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "categoryId": %d,
						  "title": "=cmd|' /C calc'!A0",
						  "description": "Uji sanitasi CSV Formula Injection",
						  "ticketType": "INCIDENT",
						  "priority": "LOW"
						}
						""".formatted(hardwareCategory.getId())))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/v1/tickets/export/csv")
				.header("Authorization", AuthTestSupport.bearer(req1Token)))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/csv"))
				.andExpect(content().string(containsString("'=cmd|' /C calc'!A0")))
				.andExpect(content().string(not(containsString("\"=cmd|"))));
	}

	private User saveUserWithPassword(String username, String email, Role role) {
		User user = TestDataFactory.user(null, username, email, true, role);
		user.setPasswordHash(passwordEncoder.encode("Pass123!"));
		return userRepository.save(user);
	}
}