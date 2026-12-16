package com.koda.kodaticket.user.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodaticket.user.dto.AuthDto;
import com.koda.kodaticket.user.exception.UserNotFoundException;
import com.koda.kodaticket.user.exception.UserRuleViolationException;
import com.koda.kodaticket.user.model.Role;
import com.koda.kodaticket.user.model.User;
import com.koda.kodaticket.user.repository.RoleRepository;
import com.koda.kodaticket.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

  private final UserRepository userRepository;
  private final RoleRepository roleRepository;
  private final PasswordEncoder passwordEncoder;
  private final AuthenticationManager authenticationManager;
  private final JwtEncoder jwtEncoder;
  private final CurrentUserService currentUserService;

  @Value("${kodaticket.jwt.issuer:kodaticket-api}")
  private String issuer;

  @Value("${app.security.jwt.audience:kodaticket-client}")
  private String audience;

  @Value("${app.security.jwt.expiration-seconds:3600}")
  private long expirationSeconds;

  @Transactional
  public AuthDto.UserSummary register(AuthDto.RegisterRequest request) {
    if (userRepository.existsByUsername(request.username().trim())) {
      throw new UserRuleViolationException("Username sudah digunakan");
    }
    if (userRepository.existsByEmail(request.email().trim().toLowerCase())) {
      throw new UserRuleViolationException("Email sudah terdaftar");
    }
    if (request.employeeNumber() != null && !request.employeeNumber().isBlank()
        && userRepository.existsByEmployeeNumber(request.employeeNumber().trim())) {
      throw new UserRuleViolationException("Nomor pegawai sudah terdaftar");
    }

    Role requesterRole = roleRepository.findByCode(Role.RoleCode.REQUESTER)
        .orElseThrow(() -> new UserNotFoundException("Role default REQUESTER tidak ditemukan"));

    User user = User.builder()
        .username(request.username().trim())
        .employeeNumber(request.employeeNumber() != null && !request.employeeNumber().isBlank()
            ? request.employeeNumber().trim()
            : null)
        .fullName(request.fullName().trim())
        .email(request.email().trim().toLowerCase())
        .phone(request.phone())
        .passwordHash(passwordEncoder.encode(request.password()))
        .isActive(true)
        .roles(Set.of(requesterRole))
        .build();

    User saved = userRepository.save(user);
    return toSummary(saved);
  }

  @Transactional(readOnly = true)
  public AuthDto.TokenResponse login(AuthDto.LoginRequest request) {
    User user = userRepository.findByUsername(request.usernameOrEmail().trim())
        .or(() -> userRepository.findByEmail(request.usernameOrEmail().trim().toLowerCase()))
        .orElseThrow(() -> new BadCredentialsException("Kredensial tidak valid"));

    if (!Boolean.TRUE.equals(user.getIsActive())) {
      throw new BadCredentialsException("Akun pengguna tidak aktif");
    }

    authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(user.getUsername(), request.password()));

    Instant now = Instant.now();
    List<String> roleCodes = user.getRoles().stream()
        .map(r -> r.getCode().name())
        .toList();

    String effectiveIssuer = (issuer != null && !issuer.isBlank()) ? issuer : "kodaticket-api";
    String effectiveAudience = (audience != null && !audience.isBlank()) ? audience : "kodaticket-client";
    long effectiveExpiration = expirationSeconds > 0 ? expirationSeconds : 3600L;

    JwtClaimsSet claims = JwtClaimsSet.builder()
        .issuer(effectiveIssuer)
        .audience(List.of(effectiveAudience))
        .subject(user.getUsername())
        .issuedAt(now)
        .expiresAt(now.plusSeconds(effectiveExpiration))
        .claim("userId", user.getId())
        .claim("roles", roleCodes)
        .build();

    String token = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

    return new AuthDto.TokenResponse(token, "Bearer", effectiveExpiration, toSummary(user));
  }

  @Transactional(readOnly = true)
  public AuthDto.UserSummary getCurrentUserProfile() {
    return toSummary(currentUserService.getCurrentUser());
  }

  private AuthDto.UserSummary toSummary(User user) {
    return new AuthDto.UserSummary(
        user.getId(),
        user.getUsername(),
        user.getFullName(),
        user.getEmail(),
        user.getRoles().stream().map(r -> r.getCode().name()).collect(Collectors.toUnmodifiableSet()));
  }
}