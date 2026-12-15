package com.koda.kodaticket.ticket.attachment.controller;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriComponentsBuilder;

import com.koda.kodaticket.ticket.attachment.dto.TicketAttachmentDto;
import com.koda.kodaticket.ticket.attachment.service.TicketAttachmentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Profile("dev")
@Tag(name = "Ticket Attachment", description = "Ticket Upload and Download API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/tickets/{ticketId}/attachment")
public class TicketAttachmentController {
  private final TicketAttachmentService service;

  // Upload attachment
  @Operation(summary = "Upload File")
  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<TicketAttachmentDto.response> upload(@PathVariable long ticketId,
      @RequestParam MultipartFile file) {
    var attachment = service.upload(ticketId, file);

    URI location = UriComponentsBuilder
        .fromPath("/api/v1/tickets/{ticketId}" + "/attachment/{fileId}/download")
        .buildAndExpand(ticketId, attachment.getId())
        .toUri();

    return ResponseEntity.created(location).body(
        TicketAttachmentDto.response.from(attachment));
  }

  // Download attachment
  @Operation(summary = "Download File")
  @GetMapping("/{fileId}/download")
  public ResponseEntity<Resource> download(
      @PathVariable long ticketId,
      @PathVariable UUID fileId) {

    // Mengambil metadata dan resource file.
    var result = service.download(ticketId, fileId);
    var metadata = result.metadata();

    // Menentukan nama file ketika di-download.
    String disposition = ContentDisposition
        .attachment()
        .filename(
            metadata.getOriginalFilename(),
            StandardCharsets.UTF_8)
        .build()
        .toString();

    return ResponseEntity.ok()
        // Menentukan tipe file.
        .contentType(
            MediaType.parseMediaType(
                metadata.getContentType()))
        // Menentukan ukuran file.
        .contentLength(metadata.getFileSize())
        // Menginstruksikan browser untuk download.
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            disposition)
        // Mencegah MIME Type sniffing.
        .header(
            "X-Content-Type-Options",
            "nosniff")
        // Mencegah penyimpanan response pada cache.
        .cacheControl(CacheControl.noStore())
        // Mengirimkan resource file.
        .body(result.resource());
  }
}
