package com.koda.kodaticket.ticket.repository;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import com.koda.kodaticket.ticket.model.Ticket;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Repository
@Primary
public class InMemoryTicketRepository implements TicketRepository {
  private final ConcurrentNavigableMap<Long, Ticket> tickets = new ConcurrentSkipListMap<>(
      Map.of(
          1L, new Ticket(
              1L,
              "TKT-2026-001",
              "Aplikasi crash saat upload foto profil",
              "Setiap kali mengunggah file JPG di atas 2MB, aplikasi langsung force close.",
              "Budi Santoso",
              "BUG",
              "HIGH",
              "OPEN",
              null),
          2L, new Ticket(
              2L,
              "TKT-2026-002",
              "Permintaan reset password akun admin",
              "User lupa password dan email pemulihan tidak masuk ke inbox.",
              "Siti Aminah",
              "ACCOUNT",
              "MEDIUM",
              "IN_PROGRESS",
              null),
          3L, new Ticket(
              3L,
              "TKT-2026-003",
              "Penambahan fitur export laporan ke PDF",
              "Tim finance membutuhkan tombol export PDF pada halaman rekap bulanan.",
              "Andi Wijaya",
              "FEATURE_REQUEST",
              "LOW",
              "RESOLVED",
              null)));

  private final AtomicLong lastId = new AtomicLong(tickets.lastKey());

  @PostConstruct
  void initSeedData() {
    log.info("Ticket repository initialized with {} tickets", tickets.size());
  }

  @PreDestroy
  public void shutdown() {
    log.info("Ticket repository shutting down");
  }

  @Override
  public Optional<Ticket> findById(long id) {
    return Optional.ofNullable(tickets.get(id));
  }

  // Create
  @Override
  public Ticket create(Ticket ticket) {
    long id = lastId.incrementAndGet();

    Ticket savedTicket = new Ticket(
        id,
        ticket.ticketNumber(),
        ticket.title(),
        ticket.description(),
        ticket.reporterName(),
        ticket.category(),
        ticket.priority(),
        ticket.status(),
        null);

    tickets.putIfAbsent(id, savedTicket);
    return savedTicket;
  }

  // Atomic Insert
  @Override
  public boolean insertIfAbsent(Ticket ticket) {
    Objects.requireNonNull(ticket, "Ticket is required");

    boolean inserted = tickets.putIfAbsent(ticket.id(), ticket) == null;

    if (inserted) {
      lastId.accumulateAndGet(ticket.id(), Math::max);
    }

    return inserted;
  }

  @Override
  public ConcurrentMap<Long, Ticket> findAll() {
    return tickets;
  }

  @Override
  public Optional<Ticket> update(Ticket ticket) {
    Objects.requireNonNull(ticket, "Ticket is required");

    Ticket previous = tickets.replace(ticket.id(), ticket);

    return previous == null ? Optional.empty() : Optional.of(ticket);
  }

  @Override
  public boolean deleteById(long id) {
    return tickets.remove(id) != null;
  }

  @Override
  public List<Ticket> findAfter(long afterId, int limit) {
    if (afterId < 0 || limit < 1 || limit > 100) {
      throw new IllegalArgumentException("Invalid pegination parameter");
    }

    return tickets.tailMap(afterId, false).values().stream().limit(limit).toList();
  }
}
