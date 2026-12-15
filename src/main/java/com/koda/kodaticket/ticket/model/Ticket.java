package com.koda.kodaticket.ticket.model;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.ticket.attachment.model.TicketAttachment;
import com.koda.kodaticket.ticket.comment.model.TicketComment;
import com.koda.kodaticket.ticket.history.model.TicketHistory;
import com.koda.kodaticket.user.model.User;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tickets", uniqueConstraints = @UniqueConstraint(name = "uq_tickets_ticket_number", columnNames = "ticket_number"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ticket {

  public enum TicketType {
    INCIDENT,
    SERVICE_REQUEST,
    PROBLEM,
    CHANGE_REQUEST
  }

  public enum TicketPriority {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
  }

  public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    PENDING,
    RESOLVED,
    CLOSED,
    CANCELLED
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "ticket_number", nullable = false, length = 30)
  private String ticketNumber;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "requester_id", nullable = false)
  private User requester;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "category_id", nullable = false)
  private Category category;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "support_team_id", nullable = false)
  private SupportTeam supportTeam;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "assignee_id")
  private User assignee;

  @Column(name = "title", nullable = false, length = 200)
  private String title;

  @Column(name = "description", nullable = false, columnDefinition = "text")
  private String description;

  @Enumerated(EnumType.STRING)
  @Column(name = "ticket_type", nullable = false, length = 30)
  private TicketType ticketType;

  @Enumerated(EnumType.STRING)
  @Column(name = "priority", nullable = false, length = 20)
  private TicketPriority priority;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  @Builder.Default
  private TicketStatus status = TicketStatus.OPEN;

  @Column(name = "pending_reason", columnDefinition = "text")
  private String pendingReason;

  @Column(name = "resolution_summary", columnDefinition = "text")
  private String resolutionSummary;

  @Column(name = "cancellation_reason", columnDefinition = "text")
  private String cancellationReason;

  @Version
  @Column(name = "version", nullable = false)
  private Long version;

  @Column(name = "assigned_at")
  private OffsetDateTime assignedAt;

  @Column(name = "started_at")
  private OffsetDateTime startedAt;

  @Column(name = "resolved_at")
  private OffsetDateTime resolvedAt;

  @Column(name = "closed_at")
  private OffsetDateTime closedAt;

  @Column(name = "cancelled_at")
  private OffsetDateTime cancelledAt;

  @OneToMany(mappedBy = "ticket", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private List<TicketComment> comments = new ArrayList<>();

  @OneToMany(mappedBy = "ticket", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private List<TicketAttachment> attachments = new ArrayList<>();

  @OneToMany(mappedBy = "ticket", fetch = FetchType.LAZY, cascade = CascadeType.PERSIST)
  @Builder.Default
  private List<TicketHistory> histories = new ArrayList<>();

  @Column(name = "created_at", nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

  @PrePersist
  protected void onCreate() {
    OffsetDateTime now = OffsetDateTime.now();
    if (this.createdAt == null) {
      this.createdAt = now;
    }
    this.updatedAt = now;
    if (this.status == null) {
      this.status = TicketStatus.OPEN;
    }
  }

  @PreUpdate
  protected void onUpdate() {
    this.updatedAt = OffsetDateTime.now();
  }
}