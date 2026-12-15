package com.koda.kodaticket.support;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.team.model.SupportTeamMember;
import com.koda.kodaticket.ticket.comment.model.TicketComment;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.user.model.Role;
import com.koda.kodaticket.user.model.User;

public final class TestDataFactory {

  private TestDataFactory() {
  }

  public static Role role(Long id, Role.RoleCode code) {
    Role role = new Role();
    role.setId(id);
    role.setCode(code);
    role.setName(code.name());
    return role;
  }

  public static Role role(Long id, String code) {
    return role(id, Role.RoleCode.valueOf(code));
  }

  public static User user(Long id, String username, String email, boolean active, Role... roles) {
    User user = new User();
    user.setId(id);
    user.setUsername(username);
    user.setEmail(email);
    user.setPasswordHash("$2a$10$hashedPasswordPlaceholder");
    user.setFullName(username);
    user.setIsActive(active);
    user.setRoles(Set.of(roles));
    return user;
  }

  public static SupportTeam supportTeam(Long id, String code, String name, boolean active) {
    SupportTeam team = new SupportTeam();
    team.setId(id);
    team.setCode(code);
    team.setName(name);
    team.setDescription("Deskripsi " + name);
    team.setIsActive(active);
    return team;
  }

  public static SupportTeam supportTeam(Long id, String name, boolean active) {
    return supportTeam(id, toCode(name), name, active);
  }

  public static SupportTeamMember teamMember(Long id, SupportTeam team, User user,
      SupportTeamMember.MemberRole memberRole, boolean active) {
    SupportTeamMember member = new SupportTeamMember();
    member.setId(id);
    member.setSupportTeam(team);
    member.setUser(user);
    member.setMemberRole(memberRole);
    member.setIsActive(active);
    return member;
  }

  public static SupportTeamMember teamMember(Long id, SupportTeam team, User user, boolean active) {
    boolean isSupervisor = user.getRoles() != null && user.getRoles().stream()
        .anyMatch(r -> r.getCode() == Role.RoleCode.SUPERVISOR);
    SupportTeamMember.MemberRole role = isSupervisor
        ? SupportTeamMember.MemberRole.SUPERVISOR
        : SupportTeamMember.MemberRole.AGENT;
    return teamMember(id, team, user, role, active);
  }

  public static Category category(Long id, String code, String name, SupportTeam supportTeam, boolean active) {
    Category category = new Category();
    category.setId(id);
    category.setCode(code);
    category.setName(name);
    category.setDescription("Kategori " + name);
    category.setSupportTeam(supportTeam);
    category.setIsActive(active);
    return category;
  }

  public static Category category(Long id, String name, SupportTeam supportTeam, boolean active) {
    return category(id, toCode(name), name, supportTeam, active);
  }

  public static Ticket ticket(Long id, String ticketNumber, User requester, Category category,
      SupportTeam supportTeam, User assignee, Ticket.TicketStatus status) {
    Ticket ticket = new Ticket();
    ticket.setId(id);
    ticket.setTicketNumber(ticketNumber);
    ticket.setTitle("Judul " + ticketNumber);
    ticket.setDescription("Deskripsi kendala " + ticketNumber);
    ticket.setRequester(requester);
    ticket.setCategory(category);
    ticket.setSupportTeam(supportTeam);
    ticket.setAssignee(assignee);
    ticket.setTicketType(Ticket.TicketType.INCIDENT);
    ticket.setPriority(Ticket.TicketPriority.HIGH);
    ticket.setStatus(status);
    ticket.setVersion(0L);
    return ticket;
  }

  public static TicketComment comment(Long id, Ticket ticket, User author, String body, boolean internal) {
    TicketComment comment = new TicketComment();
    comment.setId(id);
    comment.setTicket(ticket);
    comment.setAuthor(author);
    comment.setContent(body);
    comment.setIsInternal(internal);
    return comment;
  }

  private static String toCode(String name) {
    String normalized = Arrays.stream(name.trim().split("[^A-Za-z0-9]+"))
        .filter(s -> !s.isBlank())
        .map(s -> s.toUpperCase(Locale.ROOT))
        .reduce((a, b) -> a + "_" + b)
        .orElse("CODE");
    String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
    String candidate = normalized + "_" + suffix;
    return candidate.length() > 50 ? candidate.substring(0, 50) : candidate;
  }
}