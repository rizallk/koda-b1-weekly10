package com.koda.kodaticket.ticket.controller;

import java.net.URI;
import java.util.List;
import java.util.Objects;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.koda.kodaticket.ticket.dto.TicketDto;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.ticket.service.TicketService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

// @CrossOrigin(origins = "http://localhost:5173")
@Tag(name = "Ticket", description = "Ticket Management API")
@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {
  private final TicketService service;

  public TicketController(TicketService service) {
    this.service = Objects.requireNonNull(service);
  }

  @Operation(summary = "Get Ticket by ID")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Ticket found"),
      @ApiResponse(responseCode = "400", description = "Invalid ticket ID", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Ticket not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping("/{id}")
  public ResponseEntity<TicketDto.response> findById(@PathVariable long id) {
    if (id <= 0) {
      return ResponseEntity.badRequest().build();
    }

    return ResponseEntity.of(service.findById(id).map(TicketDto.response::from));
  }

  @Operation(summary = "Get All Tickets")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Tickets found"),
  })
  @GetMapping("/all")
  public ResponseEntity<List<TicketDto.response>> findAll() {
    List<TicketDto.response> response = service.findAll().stream()
        .map(TicketDto.response::from)
        .toList();

    return ResponseEntity.ok(response);
  }

  // Pagination
  @Operation(summary = "Get All Tickets with Pagination")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Tickets with pagination found"),
  })
  @GetMapping
  public ResponseEntity<TicketDto.pageResponse> findPage(
      @Valid @ParameterObject TicketDto.filterRequest filters) {
    var page = service.findPage(filters);
    var response = TicketDto.pageResponse.from(page);

    return ResponseEntity.ok(response);
  }

  @Operation(summary = "Create Ticket")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Ticket created successfully"),
      @ApiResponse(responseCode = "400", description = "Invalid ticket", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Category not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping
  public ResponseEntity<TicketDto.response> create(@Valid @RequestBody TicketDto.request request) {
    Ticket createdTicket = service.create(request);

    URI location = ServletUriComponentsBuilder
        .fromCurrentRequest()
        .path("/{id}")
        .buildAndExpand(createdTicket.getId())
        .toUri();

    return ResponseEntity.created(location).body(TicketDto.response.from(createdTicket));
  }

  @Operation(summary = "Update Ticket")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Ticket updated successfully"),
      @ApiResponse(responseCode = "400", description = "Invalid ticket", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Ticket or Category not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PutMapping("/{id}")
  public ResponseEntity<TicketDto.response> update(
      @PathVariable @Positive long id,
      @Valid @RequestBody TicketDto.updateRequest req) {
    return ResponseEntity.of(
        service.update(
            id,
            req.ticketNumber(),
            req.title(),
            req.description(),
            req.reporterName(),
            req.categoryId(),
            req.priority(),
            req.status())
            .map(TicketDto.response::from));
  }

  @Operation(summary = "Delete Ticket")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Ticket deleted successfully"),
      @ApiResponse(responseCode = "404", description = "Ticket not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable @Positive long id) {
    service.deleteById(id);

    return ResponseEntity.noContent().build();
  }
}