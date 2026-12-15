package com.koda.kodaticket.ticket.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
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

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.category.repository.CategoryRepository;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.team.repository.SupportTeamMemberRepository;
import com.koda.kodaticket.ticket.dto.TicketDto;
import com.koda.kodaticket.ticket.exception.InvalidTicketRequestException;
import com.koda.kodaticket.ticket.exception.TicketRuleViolationException;
import com.koda.kodaticket.ticket.history.service.TicketHistoryService;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.ticket.repository.TicketRepository;
import com.koda.kodaticket.user.model.Role;
import com.koda.kodaticket.user.model.User;
import com.koda.kodaticket.user.repository.UserRepository;
import com.koda.kodaticket.user.service.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

  @Mock
  private TicketRepository ticketRepository;
  @Mock
  private CategoryRepository categoryRepository;
  @Mock
  private UserRepository userRepository;
  @Mock
  private SupportTeamMemberRepository supportTeamMemberRepository;
  @Mock
  private TicketHistoryService ticketHistoryService;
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
    requesterRole.setName("REQUESTER");

    Role supervisorRole = new Role();
    supervisorRole.setName("SUPERVISOR");

    Role agentRole = new Role();
    agentRole.setName("AGENT");

    requester = new User();
    requester.setId(1L);
    requester.setUsername("rizal.req");
    requester.setActive(true);
    requester.setRoles(Set.of(requesterRole));

    supervisor = new User();
    supervisor.setId(2L);
    supervisor.setUsername("andi.sup");
    supervisor.setActive(true);
    supervisor.setRoles(Set.of(supervisorRole));

    agent = new User();
    agent.setId(3L);
    agent.setUsername("budi.agent");
    agent.setActive(true);
    agent.setRoles(Set.of(agentRole));

    itSupportTeam = new SupportTeam();
    itSupportTeam.setId(10L);
    itSupportTeam.setName("IT Support");
    itSupportTeam.setActive(true);

    hardwareCategory = new Category();
    hardwareCategory.setId(100L);
    hardwareCategory.setName("Hardware");
    hardwareCategory.setActive(true);
    hardwareCategory.setSupportTeam(itSupportTeam);
  }

  @Test
  @DisplayName("Create Ticket: otomatis menentukan Support Team dari Category, status OPEN, assignee null, dan nomor unik")
  void createTicket_ShouldAutoRouteToCategorySupportTeamWithOpenStatus() {
    when(currentUserService.getCurrentUser()).thenReturn(requester);
    when(categoryRepository.findById(100L)).thenReturn(Optional.of(hardwareCategory));
    when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> {
      Ticket saved = inv.getArgument(0);
      saved.setId(50L);
      return saved;
    });

    var request = new TicketDto.CreateRequest(
        "Laptop tidak bisa menyala",
        "Layar hitam setelah update BIOS",
        100L,
        Ticket.TicketType.INCIDENT,
        Ticket.TicketPriority.HIGH);

    var response = ticketService.create(request);

    assertThat(response.ticketNumber()).isNotBlank();
    assertThat(response.status()).isEqualTo(Ticket.TicketStatus.OPEN);
    assertThat(response.supportTeamId()).isEqualTo(10L);
    assertThat(response.assigneeId()).isNull();
    verify(ticketHistoryService).recordCreation(any(Ticket.class), eq(requester));
  }

  @Test
  @DisplayName("Create Ticket: menolak kategori atau support team yang tidak aktif")
  void createTicket_WhenCategoryOrTeamInactive_ShouldThrowRuleViolation() {
    hardwareCategory.setActive(false);
    when(currentUserService.getCurrentUser()).thenReturn(requester);
    when(categoryRepository.findById(100L)).thenReturn(Optional.of(hardwareCategory));

    var request = new TicketDto.CreateRequest(
        "Monitor berkedip",
        "Kabel HDMI bermasalah",
        100L,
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
    when(ticketRepository.findById(50L)).thenReturn(Optional.of(ticket));
    when(supportTeamMemberRepository.existsBySupportTeamIdAndUserIdAndActiveTrue(10L, 2L)).thenReturn(true);
    when(userRepository.findById(3L)).thenReturn(Optional.of(agent));
    when(supportTeamMemberRepository.existsBySupportTeamIdAndUserIdAndActiveTrue(10L, 3L)).thenReturn(true);

    ticketService.assign(50L, new TicketDto.AssignRequest(3L, 0L));

    assertThat(ticket.getAssignee()).isEqualTo(agent);
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.OPEN);
    verify(ticketHistoryService).recordAssignment(eq(ticket), eq(supervisor), isNull(), eq(agent));
  }

  @Test
  @DisplayName("Assign Ticket: menolak supervisor dari luar support team terkait")
  void assignTicket_BySupervisorOutsideTeam_ShouldThrowAccessDenied() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.OPEN, null);

    when(currentUserService.getCurrentUser()).thenReturn(supervisor);
    when(ticketRepository.findById(50L)).thenReturn(Optional.of(ticket));
    when(supportTeamMemberRepository.existsBySupportTeamIdAndUserIdAndActiveTrue(10L, 2L)).thenReturn(false);

    assertThatThrownBy(() -> ticketService.assign(50L, new TicketDto.AssignRequest(3L, 0L)))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  @DisplayName("Lifecycle: Start Working -> Hold (wajib reason) -> Continue -> Resolve (wajib summary) -> Confirm")
  void fullTicketLifecycle_ShouldTransitionProperlyAndSetTimestamps() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.OPEN, agent);

    // 1. Start Working (OPEN -> IN_PROGRESS)
    when(currentUserService.getCurrentUser()).thenReturn(agent);
    when(ticketRepository.findById(50L)).thenReturn(Optional.of(ticket));
    ticketService.startWorking(50L, 0L);
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.IN_PROGRESS);

    // 2. Hold tanpa reason -> gagal
    assertThatThrownBy(() -> ticketService.hold(50L, new TicketDto.HoldRequest("   ", 0L)))
        .isInstanceOf(InvalidTicketRequestException.class);

    // 3. Hold dengan reason (IN_PROGRESS -> PENDING)
    ticketService.hold(50L, new TicketDto.HoldRequest("Menunggu sparepart RAM dari vendor", 0L));
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.PENDING);

    // 4. Continue (PENDING -> IN_PROGRESS)
    ticketService.continueWorking(50L, 0L);
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.IN_PROGRESS);

    // 5. Resolve tanpa summary -> gagal
    assertThatThrownBy(() -> ticketService.resolve(50L, new TicketDto.ResolveRequest("", 0L)))
        .isInstanceOf(InvalidTicketRequestException.class);

    // 6. Resolve dengan summary (IN_PROGRESS -> RESOLVED)
    ticketService.resolve(50L, new TicketDto.ResolveRequest("Modul RAM diganti dan lulus stress test", 0L));
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.RESOLVED);
    assertThat(ticket.getResolvedAt()).isNotNull();

    // 7. Confirm oleh Requester (RESOLVED -> CLOSED)
    when(currentUserService.getCurrentUser()).thenReturn(requester);
    ticketService.confirmResolution(50L, 0L);
    assertThat(ticket.getStatus()).isEqualTo(Ticket.TicketStatus.CLOSED);
    assertThat(ticket.getClosedAt()).isNotNull();
  }

  @Test
  @DisplayName("Lifecycle Invalid: menolak Confirm langsung dari status OPEN atau IN_PROGRESS")
  void confirmResolution_WhenNotResolved_ShouldThrowRuleViolation() {
    Ticket ticket = buildTicket(Ticket.TicketStatus.IN_PROGRESS, agent);
    when(currentUserService.getCurrentUser()).thenReturn(requester);
    when(ticketRepository.findById(50L)).thenReturn(Optional.of(ticket));

    assertThatThrownBy(() -> ticketService.confirmResolution(50L, 0L))
        .isInstanceOf(TicketRuleViolationException.class);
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