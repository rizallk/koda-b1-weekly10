package com.koda.kodaticket.ticket.model;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import com.koda.kodaticket.category.model.Category;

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
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tickets")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Ticket {

  public enum Priority {
    LOW,
    MEDIUM,
    HIGH,
    URGENT
  }

  public enum Status {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false, updatable = false)
  @Setter(AccessLevel.NONE)
  private Long id;

  @NotNull(message = "Category wajib diisi")
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "category_id", nullable = false)
  private Category category;

  @NotBlank(message = "Nomor tiket wajib diisi")
  @Size(max = 100)
  @Column(name = "ticket_number", nullable = false, unique = true, length = 100)
  private String ticketNumber;

  @NotBlank(message = "Judul tiket wajib diisi")
  @Size(max = 100)
  @Column(name = "title", nullable = false, length = 100)
  private String title;

  @Size(max = 255)
  @Column(name = "description", length = 255)
  private String description;

  @NotBlank(message = "Nama pelapor wajib diisi")
  @Size(max = 60)
  @Column(name = "reporter_name", nullable = false, length = 60)
  private String reporterName;

  @NotNull(message = "Prioritas wajib diisi")
  @Enumerated(EnumType.STRING)
  @Column(name = "priority", nullable = false, length = 20)
  private Priority priority;

  @NotNull(message = "Status wajib diisi")
  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  private Status status;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  @Setter(AccessLevel.NONE)
  private Instant createdAt;

  public Ticket(Category category, String ticketNumber, String title, String description, String reporterName,
      Priority priority, Status status) {
    this.category = category;
    this.ticketNumber = ticketNumber;
    this.title = title;
    this.description = description;
    this.reporterName = reporterName;
    this.priority = priority;
    this.status = status;
  }
}