package com.koda.kodaticket.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.koda.kodaticket.user.dto.AuthDto;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public final class AuthTestSupport {

  private AuthTestSupport() {
  }

  public static String loginAndGetToken(MockMvc mockMvc, ObjectMapper objectMapper,
      String usernameOrEmail, String password) throws Exception {
    String body = objectMapper.writeValueAsString(
        new AuthDto.LoginRequest(usernameOrEmail, password));

    String response = mockMvc.perform(post("/api/v1/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content(body))
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString();

    JsonNode json = objectMapper.readTree(response);
    return json.get("accessToken").asText();
  }

  public static String bearer(String token) {
    return "Bearer " + token;
  }
}