package com.koda.kodadesk.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodadesk.config.JwtProperties;
import com.koda.kodadesk.config.PostgresTestContainerConfig;
import com.koda.kodadesk.user.model.User;
import com.koda.kodadesk.user.repository.UserRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestContainerConfig.class)
@Transactional
class SecurityAndRbacIntegrationTest {

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private ObjectMapper objectMapper;
	@Autowired
	private JwtEncoder jwtEncoder;
	@Autowired
	private JwtProperties jwtProperties;
	@Autowired
	private UserRepository userRepository;

	@Test
	@DisplayName("Register hanya memberikan role REQUESTER dan Login menghasilkan Bearer JWT valid")
	void registerAndLogin_ShouldGrantOnlyRequesterRoleAndIssueJwt() throws Exception {
		registerUser("user.baru", "EMP-9002", "User Baru", "user.baru@koda.local", "PasswordKuat123!");
		String token = loginAndExtractToken("user.baru", "PasswordKuat123!");
		assertThat(token).isNotBlank();

		mockMvc.perform(get("/api/v1/auth/me")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("user.baru"))
				.andExpect(jsonPath("$.roles[0]").value("REQUESTER"));

		mockMvc.perform(get("/api/v1/auth/me"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/v1/auth/me")
				.header("Authorization", "Bearer token.palsu.invalid"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("Login dengan password salah ditolak 401 Unauthorized")
	void login_WithWrongPassword_ShouldReturn401() throws Exception {
		registerUser("user.wrongpw", "EMP-9003", "User Wrong PW", "wrongpw@koda.local", "PasswordKuat123!");

		mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "usernameOrEmail": "user.wrongpw",
						  "password": "PasswordSalah999!"
						}
						"""))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("JwtDecoder menolak token dengan issuer salah, audience salah, audience kosong, atau kedaluwarsa")
	void protectedEndpoint_WithInvalidJwtClaims_ShouldReturn401() throws Exception {
		Instant now = Instant.now();

		String wrongIssuerToken = encodeJwt(
				"https://untrusted-issuer.local",
				List.of(jwtProperties.audience()),
				now,
				now.plusSeconds(300),
				"user.claims",
				List.of("REQUESTER"));

		String wrongAudienceToken = encodeJwt(
				jwtProperties.issuer(),
				List.of("other-client"),
				now,
				now.plusSeconds(300),
				"user.claims",
				List.of("REQUESTER"));

		String missingAudienceToken = encodeJwt(
				jwtProperties.issuer(),
				null,
				now,
				now.plusSeconds(300),
				"user.claims",
				List.of("REQUESTER"));

		String expiredToken = encodeJwt(
				jwtProperties.issuer(),
				List.of(jwtProperties.audience()),
				now.minusSeconds(1200),
				now.minusSeconds(600),
				"user.claims",
				List.of("REQUESTER"));

		mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + wrongIssuerToken))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + wrongAudienceToken))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + missingAudienceToken))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + expiredToken))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("RBAC: REQUESTER ditolak 403 Forbidden saat mengakses endpoint ADMIN dan SUPERVISOR")
	void requester_ShouldBeForbiddenFromAdminAndSupervisorEndpoints() throws Exception {
		registerUser("req.rbac", "EMP-9004", "Requester RBAC", "req.rbac@koda.local", "PasswordKuat123!");
		String reqToken = loginAndExtractToken("req.rbac", "PasswordKuat123!");

		mockMvc.perform(get("/api/v1/users")
				.header("Authorization", "Bearer " + reqToken))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/v1/categories")
				.header("Authorization", "Bearer " + reqToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "supportTeamId": 1,
						  "code": "UNAUTHORIZED_CAT",
						  "name": "Unauthorized Category",
						  "description": "Should fail with 403"
						}
						"""))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/v1/support-teams")
				.header("Authorization", "Bearer " + reqToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "code": "UNAUTHORIZED_TEAM",
						  "name": "Unauthorized Team",
						  "description": "Should fail with 403"
						}
						"""))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/v1/tickets/1/assign")
				.header("Authorization", "Bearer " + reqToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "assigneeId": 1,
						  "version": 0
						}
						"""))
				.andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("Akun nonaktif ditolak 403 saat memakai token lama dan 401 saat login ulang")
	void inactiveUser_ShouldBeRejectedOnProtectedEndpointAndLogin() throws Exception {
		registerUser("user.nonaktif", "EMP-9005", "User Nonaktif", "nonaktif@koda.local", "PasswordKuat123!");
		String token = loginAndExtractToken("user.nonaktif", "PasswordKuat123!");

		User user = userRepository.findByUsername("user.nonaktif").orElseThrow();
		user.setIsActive(false);
		userRepository.saveAndFlush(user);

		mockMvc.perform(get("/api/v1/auth/me")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "usernameOrEmail": "user.nonaktif",
						  "password": "PasswordKuat123!"
						}
						"""))
				.andExpect(status().isUnauthorized());
	}

	private void registerUser(String username, String employeeNumber, String fullName, String email, String password)
			throws Exception {
		mockMvc.perform(post("/api/v1/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "username": "%s",
						  "employeeNumber": "%s",
						  "fullName": "%s",
						  "email": "%s",
						  "phone": "081234567891",
						  "password": "%s"
						}
						""".formatted(username, employeeNumber, fullName, email, password)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.roles[0]").value("REQUESTER"));
	}

	private String loginAndExtractToken(String usernameOrEmail, String password) throws Exception {
		String loginResponse = mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "usernameOrEmail": "%s",
						  "password": "%s"
						}
						""".formatted(usernameOrEmail, password)))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();

		JsonNode json = objectMapper.readTree(loginResponse);
		return json.get("accessToken").asText();
	}

	private String encodeJwt(
			String issuer,
			List<String> audiences,
			Instant issuedAt,
			Instant expiresAt,
			String subject,
			List<String> roles) {
		JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
				.issuer(issuer)
				.subject(subject)
				.issuedAt(issuedAt)
				.expiresAt(expiresAt)
				.claim("roles", roles);
		if (audiences != null) {
			builder.audience(audiences);
		}
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, builder.build())).getTokenValue();
	}
}