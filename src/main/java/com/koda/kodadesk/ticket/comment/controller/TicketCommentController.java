package com.koda.kodadesk.ticket.comment.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodadesk.ticket.comment.dto.TicketCommentDto;
import com.koda.kodadesk.ticket.comment.service.TicketCommentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Ticket Comments", description = "Public reply dan internal note terbatas pada scope support team")
@RestController
@RequestMapping("/api/v1/tickets/{ticketId}/comments")
@RequiredArgsConstructor
public class TicketCommentController {

  private final TicketCommentService commentService;

  @Operation(summary = "Get Komentar Tiket", description = "Menampilkan komentar tiket secara kronologis. Internal note disembunyikan untuk REQUESTER dan hanya ditampilkan bagi anggota aktif support team terkait atau ADMIN.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Daftar komentar berhasil diambil"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Tidak memiliki hak akses ke tiket ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Tiket tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping
  public ResponseEntity<List<TicketCommentDto.Response>> findAll(
      @Parameter(description = "ID tiket", example = "1") @PathVariable Long ticketId) {
    return ResponseEntity.ok(commentService.findByTicketId(ticketId));
  }

  @Operation(summary = "Tambah Komentar atau Internal Note", description = "Menambahkan public reply (`isInternal: false`) atau internal note (`isInternal: true`, khusus anggota aktif support team terkait atau ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Komentar berhasil ditambahkan"),
      @ApiResponse(responseCode = "400", description = "Isi komentar tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Tidak memiliki akses ke tiket atau tidak berhak menulis internal note", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Tiket tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping
  public ResponseEntity<TicketCommentDto.Response> create(
      @Parameter(description = "ID tiket", example = "1") @PathVariable Long ticketId,
      @Valid @RequestBody TicketCommentDto.CreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(commentService.create(ticketId, request));
  }
}