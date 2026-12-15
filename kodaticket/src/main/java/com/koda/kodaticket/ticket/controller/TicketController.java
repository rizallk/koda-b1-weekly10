package com.koda.kodaticket.ticket.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodaticket.ticket.dto.TicketDto;
import com.koda.kodaticket.ticket.history.dto.TicketHistoryDto;
import com.koda.kodaticket.ticket.service.TicketService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/tickets")
@RequiredArgsConstructor
public class TicketController {

  private final TicketService ticketService;

  @PostMapping
  @PreAuthorize("hasRole('REQUESTER')")
  public ResponseEntity<TicketDto.DetailResponse> create(@Valid @RequestBody TicketDto.CreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.create(request));
  }

  @GetMapping
  public ResponseEntity<Page<TicketDto.SummaryItem>> findAll(
      @ModelAttribute TicketDto.FilterRequest filter,
      @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
    return ResponseEntity.ok(ticketService.findAll(filter, pageable));
  }

  @GetMapping("/summary")
  public ResponseEntity<TicketDto.StatusSummaryResponse> getStatusSummary() {
    return ResponseEntity.ok(ticketService.getStatusSummary());
  }

  @GetMapping("/{id}")
  public ResponseEntity<TicketDto.DetailResponse> findById(@PathVariable Long id) {
    return ResponseEntity.ok(ticketService.findById(id));
  }

  @GetMapping("/{id}/histories")
  public ResponseEntity<List<TicketHistoryDto.Response>> getHistories(@PathVariable Long id) {
    return ResponseEntity.ok(ticketService.getHistories(id));
  }

  @PostMapping("/{id}/assign")
  @PreAuthorize("hasRole('SUPERVISOR')")
  public ResponseEntity<TicketDto.DetailResponse> assign(
      @PathVariable Long id,
      @Valid @RequestBody TicketDto.AssignRequest request) {
    return ResponseEntity.ok(ticketService.assign(id, request));
  }

  @PostMapping("/{id}/start")
  @PreAuthorize("hasRole('AGENT')")
  public ResponseEntity<TicketDto.DetailResponse> startWorking(
      @PathVariable Long id,
      @RequestBody(required = false) TicketDto.VersionedActionRequest request) {
    return ResponseEntity.ok(ticketService.startWorking(id, request));
  }

  @PostMapping("/{id}/hold")
  @PreAuthorize("hasRole('AGENT')")
  public ResponseEntity<TicketDto.DetailResponse> hold(
      @PathVariable Long id,
      @Valid @RequestBody TicketDto.HoldRequest request) {
    return ResponseEntity.ok(ticketService.hold(id, request));
  }

  @PostMapping("/{id}/continue")
  @PreAuthorize("hasRole('AGENT')")
  public ResponseEntity<TicketDto.DetailResponse> continueWorking(
      @PathVariable Long id,
      @RequestBody(required = false) TicketDto.VersionedActionRequest request) {
    return ResponseEntity.ok(ticketService.continueWorking(id, request));
  }

  @PostMapping("/{id}/resolve")
  @PreAuthorize("hasRole('AGENT')")
  public ResponseEntity<TicketDto.DetailResponse> resolve(
      @PathVariable Long id,
      @Valid @RequestBody TicketDto.ResolveRequest request) {
    return ResponseEntity.ok(ticketService.resolve(id, request));
  }

  @PostMapping("/{id}/reopen")
  @PreAuthorize("hasRole('REQUESTER')")
  public ResponseEntity<TicketDto.DetailResponse> reopen(
      @PathVariable Long id,
      @RequestBody(required = false) TicketDto.ReopenRequest request) {
    return ResponseEntity.ok(ticketService.reopen(id, request));
  }

  @PostMapping("/{id}/confirm")
  @PreAuthorize("hasRole('REQUESTER')")
  public ResponseEntity<TicketDto.DetailResponse> confirmResolution(
      @PathVariable Long id,
      @RequestBody(required = false) TicketDto.VersionedActionRequest request) {
    return ResponseEntity.ok(ticketService.confirmResolution(id, request));
  }

  @PostMapping("/{id}/cancel")
  @PreAuthorize("hasAnyRole('REQUESTER', 'SUPERVISOR')")
  public ResponseEntity<TicketDto.DetailResponse> cancel(
      @PathVariable Long id,
      @Valid @RequestBody TicketDto.CancelRequest request) {
    return ResponseEntity.ok(ticketService.cancel(id, request));
  }
}