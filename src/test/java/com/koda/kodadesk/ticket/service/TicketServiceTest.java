package com.koda.kodadesk.ticket.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.koda.kodadesk.category.model.Category;
import com.koda.kodadesk.category.repository.CategoryRepository;
import com.koda.kodadesk.team.model.SupportTeam;
import com.koda.kodadesk.team.model.SupportTeamMember;
import com.koda.kodadesk.team.repository.SupportTeamMemberRepository;
import com.koda.kodadesk.ticket.dto.TicketDto;
import com.koda.kodadesk.ticket.exception.TicketRuleViolationException;
import com.koda.kodadesk.ticket.history.service.TicketHistoryService;
import com.koda.kodadesk.ticket.model.Ticket;
import com.koda.kodadesk.ticket.repository.TicketRepository;
import com.koda.kodadesk.user.model.Role;
import com.koda.kodadesk.user.model.User;
import com.koda.kodadesk.user.repository.UserRepository;
import com.koda.kodadesk.user.service.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

  @Mock
  private TicketRepository ticketRepository;
  @Mock
  private CategoryRepository categoryRepository;
  @Mock
  private UserRepository userRepository;
  @Mock
  private SupportTeamMemberRepository memberRepository;
  @Mock
  private TicketHistoryService historyService;
  @Mock
  private CurrentUserService currentUserService;

  @InjectMocks
  private TicketService ticketService;

  private User requester;
  private User supervisor;
  private User agent;
  private SupportTeam itSupportTeam;
  private Category hardwareCategory;

  @BeforeEach
  void setUp() {
    Role requesterRole = new Role();
    requesterRole.setCode(Role.RoleCode.REQUESTER);
    requesterRole.setName("Requester");

    Role supervisorRole = new Role();
    supervisorRole.setCode(Role.RoleCode.SUPERVISOR);
    supervisorRole.setName("Supervisor");

    Role agentRole = new Role();
    agentRole.setCode(Role.RoleCode.AGENT);
    agentRole.setName("Agent");

    requester = new User();
    requester.setId(1L);
    requester.setUsername("rizal.req");
    requester.setFullName("Rizal Req");
    requester.setIsActive(true);
    requester.setRoles(Set.of(requesterRole));

    supervisor = new User();
    supervisor.setId(2L);
    supervisor.setUsername("andi.sup");
    supervisor.setFullName("Andi Sup");
    supervisor.setIsActive(true);
    supervisor.setRoles(Set.of(supervisorRole));

    agent = new User();
    agent.setId(3L);
    agent.setUsername("budi.agent");
    agent.setFullName("Budi Agent");
    agent.setIsActive(true);
    agent.setRoles(Set.of(agentRole));

    itSupportTeam = new SupportTeam();
    itSupportTeam.setId(10L);
    itSupportTeam.setCode("IT_SUPPORT");
    itSupportTeam.setName("IT Support");
    itSupportTeam.setIsActive(true);

    hardwareCategory = new Category();
    hardwareCategory.setId(100L);
    hardwareCategory.setCode("HARDWARE");
    hardwareCategory.setName("Hardware");
    hardwareCategory.setIsActive(true);
    hardwareCategory.setSupportTeam(itSupportTeam);
  }

  @Test
  @DisplayName("Create Ticket: otomatis menentukan Support Team dari Category, status OPEN, assignee null, dan nomor unik")
  void createTicket_ShouldAutoRouteToCategorySupportTeamWithOpenStatus() {
    when(currentUserService.getCurrentUser()).thenReturn(requester);
    when(categoryRepository.findWithSupportTeamById(100L)).thenReturn(Optional.of(hardwareCategory));
    when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> {
      Ticket saved = inv.getArgument(0);
      saved.setId(50L);
      return saved;
    });

    var request = new TicketDto.CreateRequest(
        100L,
        "Laptop tidak bisa menyala",
        "Layar hitam setelah update BIOS",
        Ticket.TicketType.INCIDENT,
        Ticket.TicketPriority.HIGH);

    var response = ticketService.create(request);

    assertThat(response.ticketNumber()).isNotBlank();
    assertThat(response.status()).isEqualTo(Ticket.TicketStatus.OPEN);
    assertThat(response.supportTeam().id()).isEqualTo(10L);
    assertThat(response.assignee()).isNull();
    verify(ticketRepository).save(any(Ticket.class));
  }

  @Test
  @DisplayName("Create Ticket: menolak kategori atau support team yang tidak aktif")
  void createTicket_WhenCategoryOrTeamInactive_ShouldThrowRuleViolation() {
    hardwareCategory.setIsActive(false);
    when(currentUserService.getCurrentUser()).thenReturn(requester);
    when(categoryRepository.findWithSupportTeamById(100L)).thenReturn(Optional.of(hardwareCategory));

    var request = new TicketDto.CreateRequest(
        100L,
        "Monitor berkedip",
        "Kabel HDMI bermasalah",
        Ticket.TicketType.INCIDENT,
        Ticket.TicketPriority.MEDIUM);

    assertThatThrownBy(() -> ticketService.create(request))
        .isInstanceOf(TicketRuleViolationException.class);

    verify(ticketRepository, never()).save(any());
  }

  @Test
  @DisplayName("Assign Ticket: supervisor anggota tim menugaskan agent aktif dan status tetap OPEN")
  void assignTicket_ByValidSupervisorToActiveTeamAgent_ShouldKeepStatusOpen() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.OPEN, null);

    when(currentUserService.getCurrentUser()).thenReturn(supervisor);
    when(ticketRepository.findWithDetailsById(50L)).thenReturn(Optional.of(ticket));
    when(currentUserService.isTeamSupervisor(supervisor, 10L)).thenReturn(true);
    when(userRepository.findWithRolesById(3L)).thenReturn(Optional.of(agent));
    when(currentUserService.hasRole(agent, Role.RoleCode.AGENT)).thenReturn(true);
    when(memberRepository.existsBySupportTeamIdAndUserIdAndMemberRoleAndIsActiveTrue(
        10L, 3L, SupportTeamMember.MemberRole.AGENT)).thenReturn(true);
    when(ticketRepository.saveAndFlush(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

    ticketService.assign(50L, new TicketDto.AssignRequest(3L, 0L));

    assertThat(ticket.getAssignee()).isEqualTo(agent);
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.OPEN);
  }

  @Test
  @DisplayName("Assign Ticket: menolak supervisor dari luar support team terkait")
  void assignTicket_BySupervisorOutsideTeam_ShouldThrowAccessDenied() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.OPEN, null);

    when(currentUserService.getCurrentUser()).thenReturn(supervisor);
    when(ticketRepository.findWithDetailsById(50L)).thenReturn(Optional.of(ticket));
    when(currentUserService.isTeamSupervisor(supervisor, 10L)).thenReturn(false);

    assertThatThrownBy(() -> ticketService.assign(50L, new TicketDto.AssignRequest(3L, 0L)))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  @DisplayName("Assign Ticket: menolak penugasan ke user yang tidak memiliki role AGENT")
  void assignTicket_WhenTargetIsNotAgent_ShouldThrowRuleViolation() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.OPEN, null);

    when(currentUserService.getCurrentUser()).thenReturn(supervisor);
    when(ticketRepository.findWithDetailsById(50L)).thenReturn(Optional.of(ticket));
    when(currentUserService.isTeamSupervisor(supervisor, 10L)).thenReturn(true);
    when(userRepository.findWithRolesById(2L)).thenReturn(Optional.of(supervisor));
    when(currentUserService.hasRole(supervisor, Role.RoleCode.AGENT)).thenReturn(false);

    assertThatThrownBy(() -> ticketService.assign(50L, new TicketDto.AssignRequest(2L, 0L)))
        .isInstanceOf(TicketRuleViolationException.class);
    verify(ticketRepository, never()).saveAndFlush(any());
  }

  @Test
  @DisplayName("Lifecycle: Start Working -> Hold (wajib reason) -> Continue -> Resolve (wajib summary) -> Confirm")
  void fullTicketLifecycle_ShouldTransitionProperlyAndSetTimestamps() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.OPEN, agent);

    when(currentUserService.getCurrentUser()).thenReturn(agent);
    when(ticketRepository.findWithDetailsById(50L)).thenReturn(Optional.of(ticket));
    when(ticketRepository.saveAndFlush(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

    ticketService.startWorking(50L, new TicketDto.VersionedActionRequest(0L));
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.IN_PROGRESS);

    assertThatThrownBy(() -> ticketService.hold(50L, new TicketDto.HoldRequest("   ", 0L)))
        .isInstanceOf(TicketRuleViolationException.class);

    ticketService.hold(50L, new TicketDto.HoldRequest("Menunggu sparepart RAM dari vendor", 0L));
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.PENDING);

    ticketService.continueWorking(50L, new TicketDto.VersionedActionRequest(0L));
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.IN_PROGRESS);

    assertThatThrownBy(() -> ticketService.resolve(50L, new TicketDto.ResolveRequest("", 0L)))
        .isInstanceOf(TicketRuleViolationException.class);

    ticketService.resolve(50L, new TicketDto.ResolveRequest("Modul RAM diganti dan lulus stress test", 0L));
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.RESOLVED);
    assertThat(ticket.getResolvedAt()).isNotNull();

    when(currentUserService.getCurrentUser()).thenReturn(requester);
    ticketService.confirmResolution(50L, new TicketDto.VersionedActionRequest(0L));
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.CLOSED);
    assertThat(ticket.getClosedAt()).isNotNull();
  }

  @Test
  @DisplayName("Lifecycle Invalid: menolak Confirm langsung dari status OPEN atau IN_PROGRESS")
  void confirmResolution_WhenNotResolved_ShouldThrowRuleViolation() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.IN_PROGRESS, agent);
    when(currentUserService.getCurrentUser()).thenReturn(requester);
    when(ticketRepository.findWithDetailsById(50L)).thenReturn(Optional.of(ticket));

    assertThatThrownBy(() -> ticketService.confirmResolution(50L, new TicketDto.VersionedActionRequest(0L)))
        .isInstanceOf(TicketRuleViolationException.class);
  }

  @Test
  @DisplayName("Assign Ticket: menolak penugasan ke agent yang statusnya non-aktif")
  void assignTicket_WhenTargetAgentInactive_ShouldThrowRuleViolation() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.OPEN, null);
    agent.setIsActive(false);

    when(currentUserService.getCurrentUser()).thenReturn(supervisor);
    when(ticketRepository.findWithDetailsById(50L)).thenReturn(Optional.of(ticket));
    when(currentUserService.isTeamSupervisor(supervisor, 10L)).thenReturn(true);
    when(userRepository.findWithRolesById(3L)).thenReturn(Optional.of(agent));

    assertThatThrownBy(() -> ticketService.assign(50L, new TicketDto.AssignRequest(3L, 0L)))
        .isInstanceOf(TicketRuleViolationException.class);
    verify(ticketRepository, never()).saveAndFlush(any());
  }

  @Test
  @DisplayName("Reassign Ticket: supervisor mengganti assignee ke agent aktif lain dalam tim dan status tetap OPEN")
  void reassignTicket_BySupervisorToAnotherTeamAgent_ShouldUpdateAssigneeAndKeepOpen() {
    User secondAgent = new User();
    secondAgent.setId(4L);
    secondAgent.setUsername("citra.agent");
    secondAgent.setFullName("Citra Agent");
    secondAgent.setIsActive(true);
    secondAgent.setRoles(agent.getRoles());

    Ticket ticket = buildTicket(Ticket.TicketStatus.OPEN, agent);

    when(currentUserService.getCurrentUser()).thenReturn(supervisor);
    when(ticketRepository.findWithDetailsById(50L)).thenReturn(Optional.of(ticket));
    when(currentUserService.isTeamSupervisor(supervisor, 10L)).thenReturn(true);
    when(userRepository.findWithRolesById(4L)).thenReturn(Optional.of(secondAgent));
    when(currentUserService.hasRole(secondAgent, Role.RoleCode.AGENT)).thenReturn(true);
    when(memberRepository.existsBySupportTeamIdAndUserIdAndMemberRoleAndIsActiveTrue(
        10L, 4L, SupportTeamMember.MemberRole.AGENT)).thenReturn(true);
    when(ticketRepository.saveAndFlush(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

    ticketService.assign(50L, new TicketDto.AssignRequest(4L, 0L));

    assertThat(ticket.getAssignee()).isEqualTo(secondAgent);
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.OPEN);
  }

  @Test
  @DisplayName("Reopen Ticket: requester membuka kembali ticket RESOLVED menjadi IN_PROGRESS")
  void reopenTicket_ByRequesterWhenResolved_ShouldTransitionToInProgress() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.RESOLVED, agent);

    when(currentUserService.getCurrentUser()).thenReturn(requester);
    when(ticketRepository.findWithDetailsById(50L)).thenReturn(Optional.of(ticket));
    when(ticketRepository.saveAndFlush(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

    ticketService.reopen(50L, new TicketDto.ReopenRequest("Masalah kembali muncul setelah diuji ulang", 0L));

    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.IN_PROGRESS);
  }

  @Test
  @DisplayName("Cancel Ticket: requester dapat membatalkan ticket berstatus OPEN menjadi CANCELLED")
  void cancelTicket_ByRequesterWhenOpen_ShouldTransitionToCancelled() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.OPEN, null);

    when(currentUserService.getCurrentUser()).thenReturn(requester);
    when(ticketRepository.findWithDetailsById(50L)).thenReturn(Optional.of(ticket));
    when(ticketRepository.saveAndFlush(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

    ticketService.cancel(50L, new TicketDto.CancelRequest("Tiket salah input dan belum diproses", 0L));

    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.CANCELLED);
  }

  @Test
  @DisplayName("Cancel Ticket: menolak pembatalan oleh requester jika status sudah IN_PROGRESS")
  void cancelTicket_ByRequesterWhenInProgress_ShouldBeRejected() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.IN_PROGRESS, agent);

    when(currentUserService.getCurrentUser()).thenReturn(requester);
    when(ticketRepository.findWithDetailsById(50L)).thenReturn(Optional.of(ticket));

    assertThatThrownBy(() -> ticketService.cancel(
        50L, new TicketDto.CancelRequest("Ingin membatalkan tiket yang sedang dikerjakan", 0L)))
        .isInstanceOf(RuntimeException.class);
    verify(ticketRepository, never()).saveAndFlush(any());
  }

  @Test
  @DisplayName("Cancel Ticket: menolak pembatalan saat tiket berstatus PENDING meskipun oleh supervisor")
  void cancelTicket_WhenStatusPending_ShouldThrowRuleViolation() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.PENDING, agent);

    when(currentUserService.getCurrentUser()).thenReturn(supervisor);
    when(ticketRepository.findWithDetailsById(50L)).thenReturn(Optional.of(ticket));
    when(currentUserService.isTeamSupervisor(supervisor, 10L)).thenReturn(true);

    assertThatThrownBy(() -> ticketService.cancel(
        50L, new TicketDto.CancelRequest("Tidak boleh membatalkan saat PENDING", 0L)))
        .isInstanceOf(TicketRuleViolationException.class);
    verify(ticketRepository, never()).saveAndFlush(any());
  }

  private Ticket buildTicket(Ticket.TicketStatus status, User assignedAgent) {
    Ticket ticket = new Ticket();
    ticket.setId(50L);
    ticket.setTicketNumber("TKT-20261215-0001");
    ticket.setTitle("Laptop tidak bisa menyala");
    ticket.setRequester(requester);
    ticket.setCategory(hardwareCategory);
    ticket.setSupportTeam(itSupportTeam);
    ticket.setAssignee(assignedAgent);
    ticket.setStatus(status);
    ticket.setVersion(0L);
    return ticket;
  }
}