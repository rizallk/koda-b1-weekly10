package com.koda.kodaticket.ticket.service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.category.repository.CategoryRepository;
import com.koda.kodaticket.common.aspect.TrackExecutionTime;
import com.koda.kodaticket.ticket.config.TicketProperties;
import com.koda.kodaticket.ticket.dto.TicketDto;
import com.koda.kodaticket.ticket.exception.InvalidTicketRequestException;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.ticket.repository.TicketRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketService {
  private final TicketRepository ticketRepository;
  private final CategoryRepository categoryRepository;
  private final TicketProperties properties;

  public Optional<Ticket> findByIdViaSelfInvocation(long id) {
    return this.findById(id);
  }

  @TrackExecutionTime
  @Transactional(readOnly = true)
  public Optional<Ticket> findById(long id) {
    validateId(id);
    return ticketRepository.findWithCategoryById(id);
  }

  // Get all with pagination
  @TrackExecutionTime
  @Transactional(readOnly = true)
  public TicketDto.page findPage(TicketDto.filterRequest filters) {
    if (filters.afterId() < 0) {
      throw new InvalidTicketRequestException("afterId tidak boleh negatif");
    }

    if (filters.size() < 1 || filters.size() > properties.maxPageSize()) {
      throw new InvalidTicketRequestException("Page size must be between 1 and " + properties.maxPageSize());
    }

    var pageable = PageRequest.of(0, filters.size() + 1);

    List<Ticket> results = ticketRepository.findByIdGreaterThanOrderByIdAsc(filters.afterId(), pageable);

    boolean hasMore = results.size() > filters.size();
    List<Ticket> items = hasMore ? results.subList(0, filters.size()) : results;

    Long nextCursor = hasMore ? items.getLast().getId() : null;

    return new TicketDto.page(items, nextCursor);
  }

  @TrackExecutionTime
  @Transactional
  public Ticket create(TicketDto.request req) {
    Objects.requireNonNull(req, "Request tiket tidak boleh null");
    validateTicketFields(
        req.ticketNumber(),
        req.title(),
        req.reporterName(),
        req.categoryId(),
        req.priority());

    Category category = categoryRepository.findById(req.categoryId())
        .orElseThrow(() -> new EntityNotFoundException("Category dengan ID " + req.categoryId() + " tidak ditemukan"));

    Ticket.Status resolvedStatus = req.status() == null ? Ticket.Status.OPEN : req.status();

    Ticket newTicket = new Ticket(
        category,
        normalize(req.ticketNumber()),
        normalize(req.title()),
        normalize(req.description()),
        normalize(req.reporterName()),
        req.priority(),
        resolvedStatus);

    return ticketRepository.save(newTicket);
  }

  @TrackExecutionTime
  @Transactional(readOnly = true)
  public List<Ticket> findAll() {
    return ticketRepository.findAllByOrderByIdAsc();
  }

  @TrackExecutionTime
  @Transactional
  public Optional<Ticket> update(
      long id,
      String ticketNumber,
      String title,
      String description,
      String reporterName,
      Long categoryId,
      Ticket.Priority priority,
      Ticket.Status status) {
    validateId(id);
    validateTicketFields(ticketNumber, title, reporterName, categoryId, priority);

    if (status == null) {
      throw new IllegalArgumentException("Status wajib diisi");
    }

    return ticketRepository.findById(id).map(existing -> {
      Category category = categoryRepository.findById(categoryId)
          .orElseThrow(() -> new EntityNotFoundException("Category dengan ID " + categoryId + " tidak ditemukan"));

      existing.setCategory(category);
      existing.setTicketNumber(normalize(ticketNumber));
      existing.setTitle(normalize(title));
      existing.setDescription(normalize(description));
      existing.setReporterName(normalize(reporterName));
      existing.setPriority(priority);
      existing.setStatus(status);

      return existing;
    });
  }

  @TrackExecutionTime
  @Transactional
  public void deleteById(long id) {
    validateId(id);
    if (!ticketRepository.existsById(id)) {
      throw new EntityNotFoundException("Ticket dengan ID " + id + " tidak ditemukan");
    }
    ticketRepository.deleteById(id);
  }

  // ======== Helper methods
  private void validateTicketFields(
      String ticketNumber,
      String title,
      String reporterName,
      Long categoryId,
      Ticket.Priority priority) {
    if (isBlank(ticketNumber)) {
      throw new IllegalArgumentException("Nomor tiket wajib diisi");
    }
    if (isBlank(title)) {
      throw new IllegalArgumentException("Judul tiket wajib diisi");
    }
    if (isBlank(reporterName)) {
      throw new IllegalArgumentException("Nama pelapor wajib diisi");
    }
    if (categoryId == null || categoryId <= 0) {
      throw new IllegalArgumentException("Category wajib diisi dan harus positif");
    }
    if (priority == null) {
      throw new IllegalArgumentException("Prioritas wajib diisi");
    }
  }

  private boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private String normalize(String value) {
    return value == null ? null : value.strip();
  }

  private void validateId(long id) {
    if (id <= 0) {
      throw new InvalidTicketRequestException("Ticket ID <= 0");
    }
  }
}