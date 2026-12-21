package com.koda.kodadesk.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.koda.kodadesk.config.SecurityConfig;
import com.koda.kodadesk.exception.GlobalExceptionHandler;
import com.koda.kodadesk.user.dto.AuthDto;
import com.koda.kodadesk.user.service.AuthService;
import com.koda.kodadesk.user.service.CurrentUserService;
import com.koda.kodadesk.user.service.UserService;

@ActiveProfiles("test")
@WebMvcTest(controllers = { AuthController.class, UserController.class })
@Import({ GlobalExceptionHandler.class, SecurityConfig.class })
class AuthAndUserWebMvcTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private JwtDecoder jwtDecoder;
  @MockitoBean
  private AuthService authService;
  @MockitoBean
  private UserService userService;
  @MockitoBean
  private CurrentUserService currentUserService;

  @Test
  @DisplayName("POST /api/v1/auth/register berhasil mengembalikan 201 Created dengan role REQUESTER")
  void register_WithValidPayload_ShouldReturn201() throws Exception {
    var response = new AuthDto.UserSummary(
        1L, "rizal.dev", "Mohalim Rizal", "rizal@koda.local", Set.of("REQUESTER"));
    when(authService.register(any())).thenReturn(response);

    mockMvc.perform(post("/api/v1/auth/register")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {
              "username": "rizal.dev",
              "employeeNumber": "EMP-9001",
              "fullName": "Mohalim Rizal",
              "email": "rizal@koda.local",
              "phone": "081234567890",
              "password": "PasswordKuat123!"
            }
            """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.roles[0]").value("REQUESTER"));
  }

  @Test
  @DisplayName("POST /api/v1/auth/login dengan kredensial salah mengembalikan 401 Unauthorized")
  void login_WithInvalidCredentials_ShouldReturn401() throws Exception {
    when(authService.login(any())).thenThrow(new BadCredentialsException("Invalid username or password"));

    mockMvc.perform(post("/api/v1/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {
              "usernameOrEmail": "rizal.dev",
              "password": "salah"
            }
            """))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("GET /api/v1/auth/me tanpa token mengembalikan 401 Unauthorized")
  void getCurrentUser_WithoutJwt_ShouldReturn401() throws Exception {
    mockMvc.perform(get("/api/v1/auth/me"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("PUT /api/v1/users/{id}/roles oleh REQUESTER ditolak 403 Forbidden (khusus ADMIN)")
  void assignRole_AsNonAdmin_ShouldReturn403() throws Exception {
    mockMvc.perform(put("/api/v1/users/2/roles")
        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_REQUESTER")))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"roles": ["ADMIN"]}
            """))
        .andExpect(status().isForbidden());
  }
}