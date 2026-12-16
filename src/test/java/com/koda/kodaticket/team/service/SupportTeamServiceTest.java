package com.koda.kodaticket.team.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.koda.kodaticket.category.repository.CategoryRepository;
import com.koda.kodaticket.support.TestDataFactory;
import com.koda.kodaticket.team.dto.SupportTeamDto;
import com.koda.kodaticket.team.exception.SupportTeamRuleViolationException;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.team.model.SupportTeamMember;
import com.koda.kodaticket.team.repository.SupportTeamMemberRepository;
import com.koda.kodaticket.team.repository.SupportTeamRepository;
import com.koda.kodaticket.ticket.repository.TicketRepository;
import com.koda.kodaticket.user.model.Role;
import com.koda.kodaticket.user.model.User;
import com.koda.kodaticket.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class SupportTeamServiceTest {

  @Mock
  private SupportTeamRepository supportTeamRepository;
  @Mock
  private SupportTeamMemberRepository supportTeamMemberRepository;
  @Mock
  private UserRepository userRepository;
  @Mock
  private CategoryRepository categoryRepository;
  @Mock
  private TicketRepository ticketRepository;

  @InjectMocks
  private SupportTeamService supportTeamService;

  @Test
  @DisplayName("Add Member: menolak menambahkan user yang statusnya non-aktif ke Support Team")
  void addMember_WhenUserInactive_ShouldThrowRuleViolation() {
    SupportTeam team = TestDataFactory.supportTeam(10L, "IT_SUPPORT", "IT Support", true);
    Role agentRole = TestDataFactory.role(2L, Role.RoleCode.AGENT);
    User inactiveUser = TestDataFactory.user(5L, "agent.nonaktif", "inactive@koda.local", false, agentRole);

    when(supportTeamRepository.findById(10L)).thenReturn(Optional.of(team));
    when(userRepository.findById(5L)).thenReturn(Optional.of(inactiveUser));

    var request = new SupportTeamDto.AddMemberRequest(5L, SupportTeamMember.MemberRole.AGENT);

    assertThatThrownBy(() -> supportTeamService.addMember(10L, request))
        .isInstanceOf(SupportTeamRuleViolationException.class);
    verify(supportTeamMemberRepository, never()).save(any());
  }

  @Test
  @DisplayName("Deactivate Team: mengubah status active tim menjadi false")
  void deactivateTeam_ShouldMarkTeamAsInactive() {
    SupportTeam team = TestDataFactory.supportTeam(10L, "IT_SUPPORT", "IT Support", true);
    when(supportTeamRepository.findById(10L)).thenReturn(Optional.of(team));
    when(supportTeamRepository.save(any(SupportTeam.class))).thenAnswer(inv -> inv.getArgument(0));

    supportTeamService.updateStatus(10L, new SupportTeamDto.StatusRequest(false));

    assertThat(team.getIsActive()).isFalse();
  }

  @Test
  @DisplayName("Delete Team: menolak penghapusan Support Team yang masih memiliki relasi ticket")
  void deleteTeam_WhenReferencedByTickets_ShouldThrowRuleViolation() {
    SupportTeam team = TestDataFactory.supportTeam(10L, "IT_SUPPORT", "IT Support", true);
    when(supportTeamRepository.findById(10L)).thenReturn(Optional.of(team));
    when(ticketRepository.existsBySupportTeamId(10L)).thenReturn(true);

    assertThatThrownBy(() -> supportTeamService.delete(10L))
        .isInstanceOf(SupportTeamRuleViolationException.class);
    verify(supportTeamRepository, never()).delete(any());
  }
}