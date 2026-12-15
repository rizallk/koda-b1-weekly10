package com.koda.kodaticket.support;

import java.util.Set;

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

  public static Role role(Long id, String name) {
    Role role = new Role();
    role.setId(id);
    role.setName(name);
    return role;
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

  public static SupportTeam supportTeam(Long id, String name, boolean active) {
    SupportTeam team = new SupportTeam();
    team.setId(id);
    team.setName(name);
    team.setDescription("Deskripsi " + name);
    team.setIsActive(active);
    return team;
  }

  public static SupportTeamMember teamMember(Long id, SupportTeam team, User user, boolean active) {
    SupportTeamMember member = new SupportTeamMember();
    member.setId(id);
    member.setSupportTeam(team);
    member.setUser(user);
    member.setIsActive(active);
    return member;
  }

  public static Category category(Long id, String name, SupportTeam supportTeam, boolean active) {
    Category category = new Category();
    category.setId(id);
    category.setName(name);
    category.setDescription("Kategori " + name);
    category.setSupportTeam(supportTeam);
    category.setIsActive(active);
    return category;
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
}