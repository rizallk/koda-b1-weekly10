package com.koda.kodadesk.ticket.service;

import java.time.OffsetDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodadesk.category.exception.CategoryNotFoundException;
import com.koda.kodadesk.category.model.Category;
import com.koda.kodadesk.category.repository.CategoryRepository;
import com.koda.kodadesk.team.model.SupportTeam;
import com.koda.kodadesk.team.model.SupportTeamMember;
import com.koda.kodadesk.team.repository.SupportTeamMemberRepository;
import com.koda.kodadesk.ticket.config.TicketProperties;
import com.koda.kodadesk.ticket.dto.TicketDto;
import com.koda.kodadesk.ticket.exception.InvalidTicketRequestException;
import com.koda.kodadesk.ticket.exception.TicketNotFoundException;
import com.koda.kodadesk.ticket.exception.TicketRuleViolationException;
import com.koda.kodadesk.ticket.history.dto.TicketHistoryDto;
import com.koda.kodadesk.ticket.history.service.TicketHistoryService;
import com.koda.kodadesk.ticket.model.Ticket;
import com.koda.kodadesk.ticket.repository.TicketRepository;
import com.koda.kodadesk.user.exception.UserNotFoundException;
import com.koda.kodadesk.user.model.Role;
import com.koda.kodadesk.user.model.User;
import com.koda.kodadesk.user.repository.UserRepository;
import com.koda.kodadesk.user.service.CurrentUserService;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketService {

  private final TicketRepository ticketRepository;
  private final CategoryRepository categoryRepository;
  private final UserRepository userRepository;
  private final SupportTeamMemberRepository memberRepository;
  private final TicketHistoryService historyService;
  private final CurrentUserService currentUserService;
  private final TicketProperties ticketProperties;

  @Transactional
  public TicketDto.DetailResponse create(TicketDto.CreateRequest request) {
    User requester = currentUserService.getCurrentUser();

    Category category = categoryRepository.findWithSupportTeamById(request.categoryId())
        .orElseThrow(
            () -> new CategoryNotFoundException("Kategori dengan ID " + request.categoryId() + " tidak ditemukan"));

    if (!Boolean.TRUE.equals(category.getIsActive())) {
      throw new TicketRuleViolationException("Kategori sedang nonaktif dan tidak dapat digunakan");
    }

    SupportTeam supportTeam = category.getSupportTeam();
    if (!Boolean.TRUE.equals(supportTeam.getIsActive())) {
      throw new TicketRuleViolationException("Support team untuk kategori ini sedang nonaktif");
    }

    Ticket ticket = Ticket.builder()
        .ticketNumber(generateTicketNumber())
        .requester(requester)
        .category(category)
        .supportTeam(supportTeam)
        .assignee(null)
        .title(request.title().trim())
        .description(request.description().trim())
        .ticketType(request.ticketType())
        .priority(request.priority())
        .status(Ticket.TicketStatus.OPEN)
        .build();

    Ticket saved = ticketRepository.save(ticket);

    Map<String, Object> newValues = new LinkedHashMap<>();
    newValues.put("ticketNumber", saved.getTicketNumber());
    newValues.put("status", saved.getStatus().name());
    newValues.put("categoryCode", category.getCode());
    newValues.put("supportTeamCode", supportTeam.getCode());

    historyService.record(
        saved,
        requester,
        "CREATED",
        null,
        newValues,
        "Tiket dibuat dan diarahkan otomatis ke tim " + supportTeam.getName());

    return TicketDto.DetailResponse.from(saved);
  }

  @Transactional(readOnly = true)
  public Page<TicketDto.SummaryItem> findAll(TicketDto.FilterRequest filter, Pageable pageable) {
    User currentUser = currentUserService.getCurrentUser();
    Specification<Ticket> spec = buildScopedSpecification(currentUser, filter);

    int maxPageSize = ticketProperties != null ? ticketProperties.maxPageSize() : 100;
    int safeSize = Math.min(pageable.getPageSize(), maxPageSize);
    Pageable safePageable = PageRequest.of(pageable.getPageNumber(), safeSize, pageable.getSort());

    return ticketRepository.findAll(spec, safePageable).map(TicketDto.SummaryItem::from);
  }

  @Transactional(readOnly = true)
  public List<Ticket> findAllEntitiesForExport(TicketDto.FilterRequest filter) {
    User currentUser = currentUserService.getCurrentUser();
    Specification<Ticket> spec = buildScopedSpecification(currentUser, filter);
    return ticketRepository.findAll(spec, Sort.by(Sort.Direction.DESC, Ticket::getCreatedAt));
  }

  @Transactional(readOnly = true)
  public TicketDto.DetailResponse findById(Long ticketId) {
    User currentUser = currentUserService.getCurrentUser();
    Ticket ticket = getTicketWithAccessCheck(ticketId, currentUser);
    return TicketDto.DetailResponse.from(ticket);
  }

  @Transactional(readOnly = true)
  public List<TicketHistoryDto.Response> getHistories(Long ticketId) {
    User currentUser = currentUserService.getCurrentUser();
    getTicketWithAccessCheck(ticketId, currentUser);
    return historyService.findByTicketId(ticketId);
  }

  @Transactional(readOnly = true)
  public TicketDto.StatusSummaryResponse getStatusSummary() {
    User currentUser = currentUserService.getCurrentUser();
    List<TicketRepository.StatusCountProjection> projections;

    if (currentUserService.isAdmin(currentUser)) {
      projections = ticketRepository.countAllByStatus();
    } else if (currentUserService.hasRole(currentUser, Role.RoleCode.SUPERVISOR)) {
      List<Long> teamIds = currentUserService.getActiveTeamIds(currentUser);
      projections = teamIds.isEmpty() ? List.of() : ticketRepository.countByStatusForTeams(teamIds);
    } else if (currentUserService.hasRole(currentUser, Role.RoleCode.AGENT)) {
      projections = ticketRepository.countByStatusForAssignee(currentUser.getId());
    } else {
      projections = ticketRepository.countByStatusForRequester(currentUser.getId());
    }

    Map<Ticket.TicketStatus, Long> map = new EnumMap<>(Ticket.TicketStatus.class);
    for (Ticket.TicketStatus status : Ticket.TicketStatus.values()) {
      map.put(status, 0L);
    }
    long total = 0L;
    for (TicketRepository.StatusCountProjection p : projections) {
      map.put(p.getStatus(), p.getTotal());
      total += p.getTotal();
    }
    return new TicketDto.StatusSummaryResponse(total, map);
  }

  @Transactional
  public TicketDto.DetailResponse assign(Long ticketId, TicketDto.AssignRequest request) {
    User actor = currentUserService.getCurrentUser();
    Ticket ticket = getTicketEntity(ticketId);

    verifySupervisorOfTicketTeam(actor, ticket);
    verifyVersion(ticket, request != null ? request.version() : null);

    if (!Boolean.TRUE.equals(ticket.getSupportTeam().getIsActive())) {
      throw new TicketRuleViolationException("Support team pada tiket ini sedang tidak aktif");
    }

    if (ticket.getStatus() != Ticket.TicketStatus.OPEN) {
      throw new TicketRuleViolationException("Assignment hanya diizinkan saat tiket berstatus OPEN");
    }

    User assignee = userRepository.findWithRolesById(request.assigneeId())
        .orElseThrow(() -> new UserNotFoundException("Agent dengan ID " + request.assigneeId() + " tidak ditemukan"));

    if (!Boolean.TRUE.equals(assignee.getIsActive())) {
      throw new TicketRuleViolationException("Agent tidak aktif tidak dapat ditugaskan");
    }

    if (!currentUserService.hasRole(assignee, Role.RoleCode.AGENT)) {
      throw new TicketRuleViolationException("User yang dipilih tidak memiliki role AGENT");
    }

    boolean isTeamAgent = memberRepository.existsBySupportTeamIdAndUserIdAndMemberRoleAndIsActiveTrue(
        ticket.getSupportTeam().getId(),
        assignee.getId(),
        SupportTeamMember.MemberRole.AGENT);
    if (!isTeamAgent) {
      throw new TicketRuleViolationException(
          "User yang dipilih bukan anggota aktif dengan peran AGENT pada support team tiket ini");
    }

    String action = ticket.getAssignee() == null ? "ASSIGNED" : "REASSIGNED";
    Map<String, Object> oldValues = Map.of(
        "assigneeId", ticket.getAssignee() != null ? ticket.getAssignee().getId() : "UNASSIGNED",
        "status", ticket.getStatus().name());

    ticket.setAssignee(assignee);
    ticket.setAssignedAt(OffsetDateTime.now());
    Ticket saved = ticketRepository.saveAndFlush(ticket);

    Map<String, Object> newValues = Map.of(
        "assigneeId", assignee.getId(),
        "assigneeUsername", assignee.getUsername(),
        "status", saved.getStatus().name());

    historyService.record(
        saved,
        actor,
        action,
        oldValues,
        newValues,
        "Tiket ditugaskan kepada " + assignee.getFullName());

    return TicketDto.DetailResponse.from(saved);
  }

  @Transactional
  public TicketDto.DetailResponse startWorking(Long ticketId, TicketDto.VersionedActionRequest request) {
    User actor = currentUserService.getCurrentUser();
    Ticket ticket = getTicketEntity(ticketId);

    verifyAssignedAgent(actor, ticket);
    verifyVersion(ticket, request != null ? request.version() : null);

    if (ticket.getStatus() != Ticket.TicketStatus.OPEN) {
      throw new TicketRuleViolationException("Start Working hanya valid dari status OPEN");
    }

    Ticket.TicketStatus oldStatus = ticket.getStatus();
    ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
    if (ticket.getStartedAt() == null) {
      ticket.setStartedAt(OffsetDateTime.now());
    }
    Ticket saved = ticketRepository.saveAndFlush(ticket);

    historyService.record(
        saved,
        actor,
        "STARTED",
        Map.of("status", oldStatus.name()),
        Map.of("status", saved.getStatus().name()),
        "Agent mulai mengerjakan tiket");

    return TicketDto.DetailResponse.from(saved);
  }

  @Transactional
  public TicketDto.DetailResponse hold(Long ticketId, TicketDto.HoldRequest request) {
    User actor = currentUserService.getCurrentUser();
    Ticket ticket = getTicketEntity(ticketId);

    verifyAssignedAgent(actor, ticket);
    verifyVersion(ticket, request != null ? request.version() : null);

    if (ticket.getStatus() != Ticket.TicketStatus.IN_PROGRESS) {
      throw new TicketRuleViolationException("Hold hanya valid dari status IN_PROGRESS");
    }
    if (request.pendingReason() == null || request.pendingReason().isBlank()) {
      throw new TicketRuleViolationException("Alasan pending wajib diisi");
    }

    Ticket.TicketStatus oldStatus = ticket.getStatus();
    ticket.setStatus(Ticket.TicketStatus.PENDING);
    ticket.setPendingReason(request.pendingReason().trim());
    Ticket saved = ticketRepository.saveAndFlush(ticket);

    historyService.record(
        saved,
        actor,
        "HELD",
        Map.of("status", oldStatus.name()),
        Map.of("status", saved.getStatus().name(), "pendingReason", saved.getPendingReason()),
        "Tiket ditahan (PENDING): " + saved.getPendingReason());

    return TicketDto.DetailResponse.from(saved);
  }

  @Transactional
  public TicketDto.DetailResponse continueWorking(Long ticketId, TicketDto.VersionedActionRequest request) {
    User actor = currentUserService.getCurrentUser();
    Ticket ticket = getTicketEntity(ticketId);

    verifyAssignedAgent(actor, ticket);
    verifyVersion(ticket, request != null ? request.version() : null);

    if (ticket.getStatus() != Ticket.TicketStatus.PENDING) {
      throw new TicketRuleViolationException("Continue hanya valid dari status PENDING");
    }

    Ticket.TicketStatus oldStatus = ticket.getStatus();
    Map<String, Object> oldValues = new LinkedHashMap<>();
    oldValues.put("status", oldStatus.name());
    oldValues.put("pendingReason", ticket.getPendingReason());

    ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
    ticket.setPendingReason(null);
    Ticket saved = ticketRepository.saveAndFlush(ticket);

    historyService.record(
        saved,
        actor,
        "RESUMED",
        oldValues,
        Map.of("status", saved.getStatus().name()),
        "Pengerjaan tiket dilanjutkan");

    return TicketDto.DetailResponse.from(saved);
  }

  @Transactional
  public TicketDto.DetailResponse resolve(Long ticketId, TicketDto.ResolveRequest request) {
    User actor = currentUserService.getCurrentUser();
    Ticket ticket = getTicketEntity(ticketId);

    verifyAssignedAgent(actor, ticket);
    verifyVersion(ticket, request != null ? request.version() : null);

    if (ticket.getStatus() != Ticket.TicketStatus.IN_PROGRESS) {
      throw new TicketRuleViolationException("Resolve hanya valid dari status IN_PROGRESS");
    }
    if (request.resolutionSummary() == null || request.resolutionSummary().isBlank()) {
      throw new TicketRuleViolationException("Ringkasan penyelesaian wajib diisi");
    }

    Ticket.TicketStatus oldStatus = ticket.getStatus();
    ticket.setStatus(Ticket.TicketStatus.RESOLVED);
    ticket.setResolutionSummary(request.resolutionSummary().trim());
    ticket.setResolvedAt(OffsetDateTime.now());
    Ticket saved = ticketRepository.saveAndFlush(ticket);

    historyService.record(
        saved,
        actor,
        "RESOLVED",
        Map.of("status", oldStatus.name()),
        Map.of("status", saved.getStatus().name(), "resolutionSummary", saved.getResolutionSummary()),
        "Tiket diselesaikan oleh agent");

    return TicketDto.DetailResponse.from(saved);
  }

  @Transactional
  public TicketDto.DetailResponse reopen(Long ticketId, TicketDto.ReopenRequest request) {
    User actor = currentUserService.getCurrentUser();
    Ticket ticket = getTicketEntity(ticketId);

    verifyTicketRequester(actor, ticket);
    verifyVersion(ticket, request != null ? request.version() : null);

    if (ticket.getStatus() != Ticket.TicketStatus.RESOLVED) {
      throw new TicketRuleViolationException("Reopen hanya valid dari status RESOLVED");
    }

    Ticket.TicketStatus oldStatus = ticket.getStatus();
    Map<String, Object> oldValues = new LinkedHashMap<>();
    oldValues.put("status", oldStatus.name());
    oldValues.put("resolutionSummary", ticket.getResolutionSummary());
    oldValues.put("resolvedAt", ticket.getResolvedAt() != null ? ticket.getResolvedAt().toString() : null);

    ticket.setStatus(Ticket.TicketStatus.IN_PROGRESS);
    ticket.setResolvedAt(null);
    ticket.setResolutionSummary(null);
    Ticket saved = ticketRepository.saveAndFlush(ticket);

    String note = (request.reason() != null && !request.reason().isBlank())
        ? request.reason().trim()
        : "Requester membuka kembali tiket";

    historyService.record(
        saved,
        actor,
        "REOPENED",
        oldValues,
        Map.of("status", saved.getStatus().name()),
        note);

    return TicketDto.DetailResponse.from(saved);
  }

  @Transactional
  public TicketDto.DetailResponse confirmResolution(Long ticketId, TicketDto.VersionedActionRequest request) {
    User actor = currentUserService.getCurrentUser();
    Ticket ticket = getTicketEntity(ticketId);

    verifyTicketRequester(actor, ticket);
    verifyVersion(ticket, request != null ? request.version() : null);

    if (ticket.getStatus() != Ticket.TicketStatus.RESOLVED) {
      throw new TicketRuleViolationException("Confirm Resolution hanya valid dari status RESOLVED");
    }

    Ticket.TicketStatus oldStatus = ticket.getStatus();
    ticket.setStatus(Ticket.TicketStatus.CLOSED);
    ticket.setClosedAt(OffsetDateTime.now());
    Ticket saved = ticketRepository.saveAndFlush(ticket);

    historyService.record(
        saved,
        actor,
        "CLOSED",
        Map.of("status", oldStatus.name()),
        Map.of("status", saved.getStatus().name()),
        "Penyelesaian dikonfirmasi oleh requester");

    return TicketDto.DetailResponse.from(saved);
  }

  @Transactional
  public TicketDto.DetailResponse cancel(Long ticketId, TicketDto.CancelRequest request) {
    User actor = currentUserService.getCurrentUser();
    Ticket ticket = getTicketEntity(ticketId);

    boolean isRequester = ticket.getRequester().getId().equals(actor.getId());
    boolean isSupervisor = currentUserService.isTeamSupervisor(actor, ticket.getSupportTeam().getId());

    if (ticket.getStatus() == Ticket.TicketStatus.OPEN) {
      if (!isRequester && !isSupervisor) {
        throw new AccessDeniedException(
            "Hanya requester pemilik tiket atau supervisor tim yang dapat membatalkan tiket OPEN");
      }
    } else if (ticket.getStatus() == Ticket.TicketStatus.IN_PROGRESS) {
      if (!isSupervisor) {
        throw new AccessDeniedException(
            "Hanya supervisor tim yang dapat membatalkan tiket IN_PROGRESS");
      }
    } else {
      throw new TicketRuleViolationException(
          "Tiket dengan status " + ticket.getStatus()
              + " tidak dapat dibatalkan. Pembatalan hanya diizinkan pada status OPEN atau IN_PROGRESS");
    }

    verifyVersion(ticket, request != null ? request.version() : null);
    if (request.cancellationReason() == null || request.cancellationReason().isBlank()) {
      throw new TicketRuleViolationException("Alasan pembatalan wajib diisi");
    }

    Ticket.TicketStatus oldStatus = ticket.getStatus();
    ticket.setStatus(Ticket.TicketStatus.CANCELLED);
    ticket.setCancellationReason(request.cancellationReason().trim());
    ticket.setCancelledAt(OffsetDateTime.now());
    Ticket saved = ticketRepository.saveAndFlush(ticket);

    historyService.record(
        saved,
        actor,
        "CANCELLED",
        Map.of("status", oldStatus.name()),
        Map.of("status", saved.getStatus().name(), "cancellationReason", saved.getCancellationReason()),
        "Tiket dibatalkan: " + saved.getCancellationReason());

    return TicketDto.DetailResponse.from(saved);
  }

  public Ticket getTicketWithAccessCheck(Long ticketId, User user) {
    Ticket ticket = getTicketEntity(ticketId);
    if (!currentUserService.canViewTicket(user, ticket)) {
      throw new AccessDeniedException("Anda tidak memiliki hak akses ke tiket ini");
    }
    return ticket;
  }

  private Ticket getTicketEntity(Long ticketId) {
    return ticketRepository.findWithDetailsById(ticketId)
        .orElseThrow(() -> new TicketNotFoundException("Tiket dengan ID " + ticketId + " tidak ditemukan"));
  }

  private void verifyVersion(Ticket ticket, Long expectedVersion) {
    if (expectedVersion == null) {
      throw new InvalidTicketRequestException("Field version wajib disertakan untuk mendeteksi konflik data");
    }
    if (!expectedVersion.equals(ticket.getVersion())) {
      throw new OptimisticLockingFailureException(
          "Konflik konkurensi: data tiket telah diperbarui oleh pengguna lain (versi saat ini: " + ticket.getVersion()
              + ")");
    }
  }

  private void verifySupervisorOfTicketTeam(User actor, Ticket ticket) {
    if (!currentUserService.isTeamSupervisor(actor, ticket.getSupportTeam().getId())) {
      throw new AccessDeniedException(
          "Hanya supervisor aktif pada tim " + ticket.getSupportTeam().getName() + " yang diizinkan");
    }
  }

  private void verifyAssignedAgent(User actor, Ticket ticket) {
    if (ticket.getAssignee() == null || !ticket.getAssignee().getId().equals(actor.getId())) {
      throw new AccessDeniedException("Aksi ini hanya dapat dilakukan oleh agent yang ditugaskan pada tiket ini");
    }
  }

  private void verifyTicketRequester(User actor, Ticket ticket) {
    if (!ticket.getRequester().getId().equals(actor.getId())) {
      throw new AccessDeniedException("Aksi ini hanya dapat dilakukan oleh requester pemilik tiket");
    }
  }

  private Specification<Ticket> buildScopedSpecification(User user, TicketDto.FilterRequest filter) {
    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();

      if (!currentUserService.isAdmin(user)) {
        List<Long> teamIds = currentUserService.getActiveTeamIds(user);
        Predicate isRequester = cb.equal(root.get("requester").get("id"), user.getId());
        Predicate isAssignee = cb.equal(root.get("assignee").get("id"), user.getId());

        if (!teamIds.isEmpty()) {
          Predicate inMyTeams = root.get("supportTeam").get("id").in(teamIds);
          predicates.add(cb.or(isRequester, isAssignee, inMyTeams));
        } else {
          predicates.add(cb.or(isRequester, isAssignee));
        }
      }

      if (filter != null) {
        if (filter.keyword() != null && !filter.keyword().isBlank()) {
          String pattern = "%" + filter.keyword().trim().toLowerCase() + "%";
          predicates.add(cb.or(
              cb.like(cb.lower(root.get("title")), pattern),
              cb.like(cb.lower(root.get("ticketNumber")), pattern)));
        }
        if (filter.categoryId() != null) {
          predicates.add(cb.equal(root.get("category").get("id"), filter.categoryId()));
        }
        if (filter.ticketType() != null) {
          predicates.add(cb.equal(root.get("ticketType"), filter.ticketType()));
        }
        if (filter.priority() != null) {
          predicates.add(cb.equal(root.get("priority"), filter.priority()));
        }
        if (filter.status() != null) {
          predicates.add(cb.equal(root.get("status"), filter.status()));
        }
        if (filter.supportTeamId() != null) {
          predicates.add(cb.equal(root.get("supportTeam").get("id"), filter.supportTeamId()));
        }
        if (filter.assigneeId() != null) {
          predicates.add(cb.equal(root.get("assignee").get("id"), filter.assigneeId()));
        }
        if (filter.createdFrom() != null) {
          predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.createdFrom()));
        }
        if (filter.createdTo() != null) {
          predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), filter.createdTo()));
        }
      }

      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }

  private String generateTicketNumber() {
    String shortUuid = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    return "TKT-" + Year.now().getValue() + "-" + shortUuid;
  }
}