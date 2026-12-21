package com.koda.kodadesk.user.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodadesk.config.JwtProperties;
import com.koda.kodadesk.user.dto.AuthDto;
import com.koda.kodadesk.user.exception.UserNotFoundException;
import com.koda.kodadesk.user.exception.UserRuleViolationException;
import com.koda.kodadesk.user.model.Role;
import com.koda.kodadesk.user.model.User;
import com.koda.kodadesk.user.repository.RoleRepository;
import com.koda.kodadesk.user.repository.UserRepository;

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
  private final JwtProperties jwtProperties;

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

    JwtClaimsSet claims = JwtClaimsSet.builder()
        .issuer(jwtProperties.issuer())
        .audience(List.of(jwtProperties.audience()))
        .subject(user.getUsername())
        .issuedAt(now)
        .expiresAt(now.plusSeconds(jwtProperties.expirationSeconds()))
        .claim("userId", user.getId())
        .claim("roles", roleCodes)
        .build();
    JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
    String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

    return new AuthDto.TokenResponse(token, "Bearer", jwtProperties.expirationSeconds(), toSummary(user));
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