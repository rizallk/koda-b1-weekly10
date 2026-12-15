package com.koda.kodaticket.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodaticket.config.PostgresTestContainerConfig;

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

  @Test
  @DisplayName("Register hanya memberikan role REQUESTER dan Login menghasilkan Bearer JWT valid")
  void registerAndLogin_ShouldGrantOnlyRequesterRoleAndIssueJwt() throws Exception {
    // 1. Register user baru
    mockMvc.perform(post("/api/v1/auth/register")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {
              "username": "user.baru",
              "email": "user.baru@koda.local",
              "password": "PasswordKuat123!",
              "fullName": "User Baru"
            }
            """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.roles[0]").value("REQUESTER"));

    // 2. Login untuk memperoleh JWT
    String loginResponse = mockMvc.perform(post("/api/v1/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {
              "username": "user.baru",
              "password": "PasswordKuat123!"
            }
            """))
        .andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString();

    JsonNode json = objectMapper.readTree(loginResponse);
    String token = json.get("accessToken").asText();
    assertThat(token).isNotBlank();

    // 3. Akses endpoint /me menggunakan Bearer Token
    mockMvc.perform(get("/api/v1/users/me")
        .header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username").value("user.baru"));

    // 4. Token tidak valid -> 401 Unauthorized
    mockMvc.perform(get("/api/v1/users/me")
        .header("Authorization", "Bearer token.palsu.invalid"))
        .andExpect(status().isUnauthorized());
  }
}