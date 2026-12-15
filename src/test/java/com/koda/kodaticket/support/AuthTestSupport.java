package com.koda.kodaticket.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public final class AuthTestSupport {

  private AuthTestSupport() {
  }

  public static String loginAndGetToken(MockMvc mockMvc, ObjectMapper objectMapper,
      String username, String password) throws Exception {
    String body = objectMapper.writeValueAsString(
        java.util.Map.of("username", username, "password", password));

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