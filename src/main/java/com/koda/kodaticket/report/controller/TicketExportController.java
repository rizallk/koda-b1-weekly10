package com.koda.kodaticket.report.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodaticket.report.service.TicketExportService;
import com.koda.kodaticket.ticket.dto.TicketDto;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/tickets/export")
@RequiredArgsConstructor
public class TicketExportController {

  private final TicketExportService exportService;

  @GetMapping("/csv")
  public ResponseEntity<byte[]> exportCsv(@ModelAttribute TicketDto.FilterRequest filter) {
    byte[] csvBytes = exportService.exportTicketsCsv(filter);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"tickets-export.csv\"")
        .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
        .body(csvBytes);
  }
}