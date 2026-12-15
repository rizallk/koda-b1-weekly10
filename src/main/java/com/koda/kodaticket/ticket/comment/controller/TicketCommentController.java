package com.koda.kodaticket.ticket.comment.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodaticket.ticket.comment.dto.TicketCommentDto;
import com.koda.kodaticket.ticket.comment.service.TicketCommentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/tickets/{ticketId}/comments")
@RequiredArgsConstructor
public class TicketCommentController {

  private final TicketCommentService commentService;

  @GetMapping
  public ResponseEntity<List<TicketCommentDto.Response>> findAll(@PathVariable Long ticketId) {
    return ResponseEntity.ok(commentService.findByTicketId(ticketId));
  }

  @PostMapping
  public ResponseEntity<TicketCommentDto.Response> create(
      @PathVariable Long ticketId,
      @Valid @RequestBody TicketCommentDto.CreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(commentService.create(ticketId, request));
  }
}