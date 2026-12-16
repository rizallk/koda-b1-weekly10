package com.koda.kodaticket.user.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodaticket.team.model.SupportTeamMember;
import com.koda.kodaticket.team.repository.SupportTeamMemberRepository;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.user.model.Role;
import com.koda.kodaticket.user.model.User;
import com.koda.kodaticket.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CurrentUserService {

  private final UserRepository userRepository;
  private final SupportTeamMemberRepository memberRepository;

  public User getCurrentUser() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
      throw new AuthenticationCredentialsNotFoundException("Autentikasi diperlukan");
    }

    String username;
    Object principal = auth.getPrincipal();
    if (principal instanceof Jwt jwt) {
      username = jwt.getSubject();
    } else if (principal instanceof UserDetails details) {
      username = details.getUsername();
    } else {
      username = auth.getName();
    }

    User user = userRepository.findByUsername(username)
        .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Pengguna terautentikasi tidak ditemukan"));

    if (!Boolean.TRUE.equals(user.getIsActive())) {
      throw new AccessDeniedException("Akun pengguna sedang dinonaktifkan");
    }
    return user;
  }

  public boolean hasRole(User user, Role.RoleCode roleCode) {
    return user.getRoles().stream().anyMatch(r -> r.getCode() == roleCode);
  }

  public boolean isAdmin(User user) {
    return hasRole(user, Role.RoleCode.ADMIN);
  }

  public boolean isTeamSupervisor(User user, Long supportTeamId) {
    return memberRepository.existsBySupportTeamIdAndUserIdAndMemberRoleAndIsActiveTrue(
        supportTeamId,
        user.getId(),
        SupportTeamMember.MemberRole.SUPERVISOR);
  }

  public boolean isActiveTeamMember(User user, Long supportTeamId) {
    return memberRepository.existsBySupportTeamIdAndUserIdAndIsActiveTrue(supportTeamId, user.getId());
  }

  public List<Long> getActiveTeamIds(User user) {
    return memberRepository.findAllByUserIdAndIsActiveTrue(user.getId()).stream()
        .map(m -> m.getSupportTeam().getId())
        .toList();
  }

  public boolean canViewTicket(User user, Ticket ticket) {
    if (isAdmin(user)) {
      return true;
    }
    if (ticket.getRequester().getId().equals(user.getId())) {
      return true;
    }
    if (ticket.getAssignee() != null && ticket.getAssignee().getId().equals(user.getId())) {
      return true;
    }
    return isActiveTeamMember(user, ticket.getSupportTeam().getId());
  }

  public boolean canViewInternalNotes(User user, Ticket ticket) {
    if (isAdmin(user)) {
      return true;
    }
    return isActiveTeamMember(user, ticket.getSupportTeam().getId());
  }
}