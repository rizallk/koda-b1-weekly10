package com.koda.kodadesk.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import com.koda.kodadesk.config.JwtProperties;
import com.koda.kodadesk.support.TestDataFactory;
import com.koda.kodadesk.user.dto.AuthDto;
import com.koda.kodadesk.user.exception.UserRuleViolationException;
import com.koda.kodadesk.user.model.Role;
import com.koda.kodadesk.user.model.User;
import com.koda.kodadesk.user.repository.RoleRepository;
import com.koda.kodadesk.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
  @Mock
  private UserRepository userRepository;
  @Mock
  private RoleRepository roleRepository;
  @Mock
  private PasswordEncoder passwordEncoder;
  @Mock
  private AuthenticationManager authenticationManager;
  @Mock
  private JwtEncoder jwtEncoder;
  @Mock
  private CurrentUserService currentUserService;

  @InjectMocks
  private AuthService authService;

  @org.mockito.Spy
  private JwtProperties jwtProperties = new JwtProperties(
      "kodadesk-api", "kodadesk-client", 3600L, "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");

  @Test
  @DisplayName("Register: hanya memberikan role REQUESTER dan menyimpan password yang sudah di-hash")
  void register_ShouldHashPasswordAndAssignOnlyRequesterRole() {
    Role requesterRole = TestDataFactory.role(1L, Role.RoleCode.REQUESTER);
    when(userRepository.existsByUsername("rizal.dev")).thenReturn(false);
    when(userRepository.existsByEmail("rizal@koda.local")).thenReturn(false);
    when(userRepository.existsByEmployeeNumber("EMP-9001")).thenReturn(false);
    when(roleRepository.findByCode(Role.RoleCode.REQUESTER)).thenReturn(Optional.of(requesterRole));
    when(passwordEncoder.encode("SecretPass123!")).thenReturn("$2a$10$encodedHash");
    when(userRepository.save(any(User.class))).thenAnswer(inv -> {
      User u = inv.getArgument(0);
      u.setId(10L);
      return u;
    });

    var request = new AuthDto.RegisterRequest(
        "rizal.dev", "EMP-9001", "Mohalim Rizal", "rizal@koda.local", "081234567890", "SecretPass123!");
    authService.register(request);

    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(userCaptor.capture());

    User saved = userCaptor.getValue();
    assertThat(saved.getPasswordHash()).isEqualTo("$2a$10$encodedHash");
    assertThat(saved.getIsActive()).isTrue();
    assertThat(saved.getRoles())
        .extracting(Role::getCode)
        .containsExactly(Role.RoleCode.REQUESTER);
  }

  @Test
  @DisplayName("Register: menolak username atau email yang sudah terdaftar")
  void register_WhenDuplicateUsername_ShouldThrowRuleViolation() {
    when(userRepository.existsByUsername("rizal.dev")).thenReturn(true);

    var request = new AuthDto.RegisterRequest(
        "rizal.dev", "EMP-9001", "Mohalim Rizal", "rizal@koda.local", "081234567890", "SecretPass123!");

    assertThatThrownBy(() -> authService.register(request))
        .isInstanceOf(UserRuleViolationException.class);
    verify(userRepository, never()).save(any());
  }

  @Test
  @DisplayName("Login: menerbitkan JWT token ketika kredensial valid dan user aktif")
  void login_WithValidCredentials_ShouldReturnSignedJwt() {
    Role requesterRole = TestDataFactory.role(1L, Role.RoleCode.REQUESTER);
    User activeUser = TestDataFactory.user(10L, "rizal.dev", "rizal@koda.local", true, requesterRole);

    Authentication auth = new UsernamePasswordAuthenticationToken("rizal.dev", "SecretPass123!");
    when(userRepository.findByUsername("rizal.dev")).thenReturn(Optional.of(activeUser));
    when(authenticationManager.authenticate(any())).thenReturn(auth);

    Jwt mockJwt = new Jwt(
        "jwt.token.value",
        Instant.now(),
        Instant.now().plusSeconds(3600),
        Map.of("alg", "RS256"),
        Map.of("sub", "rizal.dev"));
    when(jwtEncoder.encode(any())).thenReturn(mockJwt);

    var response = authService.login(new AuthDto.LoginRequest("rizal.dev", "SecretPass123!"));

    assertThat(response.accessToken()).isEqualTo("jwt.token.value");
  }

  @Test
  @DisplayName("Login: meneruskan BadCredentialsException saat password salah")
  void login_WithInvalidPassword_ShouldThrowBadCredentials() {
    Role requesterRole = TestDataFactory.role(1L, Role.RoleCode.REQUESTER);
    User activeUser = TestDataFactory.user(10L, "rizal.dev", "rizal@koda.local", true, requesterRole);

    when(userRepository.findByUsername("rizal.dev")).thenReturn(Optional.of(activeUser));
    when(authenticationManager.authenticate(any()))
        .thenThrow(new BadCredentialsException("Bad credentials"));

    assertThatThrownBy(() -> authService.login(new AuthDto.LoginRequest("rizal.dev", "wrong")))
        .isInstanceOf(BadCredentialsException.class);
  }
}