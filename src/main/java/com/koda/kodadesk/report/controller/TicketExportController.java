package com.koda.kodadesk.report.controller;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodadesk.report.service.TicketExportService;
import com.koda.kodadesk.ticket.dto.TicketDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Reports & Export", description = "Ekspor laporan tiket ke CSV sesuai filter dan scope akses pengguna dengan proteksi CSV Formula Injection")
@RestController
@RequestMapping("/api/v1/tickets/export")
@ConditionalOnProperty(prefix = "kodadesk.ticket.export", name = "enabled", havingValue = "true")
@RequiredArgsConstructor
public class TicketExportController {

  private final TicketExportService exportService;

  @Operation(summary = "Export Tiket ke CSV", description = "Mengunduh laporan tiket dalam format UTF-8 CSV berdasarkan filter dan scope akses yang sama dengan `GET /api/v1/tickets`. Aktif saat `kodadesk.ticket.export.enabled=true`.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "File CSV berhasil dibuat", content = @Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary"))),
      @ApiResponse(responseCode = "400", description = "Parameter filter tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping("/csv")
  public ResponseEntity<byte[]> exportCsv(@ModelAttribute TicketDto.FilterRequest filter) {
    byte[] csvBytes = exportService.exportTicketsCsv(filter);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"tickets-export.csv\"")
        .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
        .body(csvBytes);
  }
}