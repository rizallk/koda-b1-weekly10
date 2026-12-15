package com.koda.kodaticket.ticket.attachment.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.koda.kodaticket.ticket.attachment.dto.TicketAttachmentDto;
import com.koda.kodaticket.ticket.attachment.model.AttachmentDownload;
import com.koda.kodaticket.ticket.attachment.service.TicketAttachmentService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/tickets/{ticketId}/attachments")
@RequiredArgsConstructor
public class TicketAttachmentController {

    private final TicketAttachmentService attachmentService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TicketAttachmentDto.Response> upload(
            @PathVariable Long ticketId,
            @RequestParam(required = false) Long commentId,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(attachmentService.upload(ticketId, commentId, file));
    }

    @GetMapping
    public ResponseEntity<List<TicketAttachmentDto.Response>> list(@PathVariable Long ticketId) {
        return ResponseEntity.ok(attachmentService.listByTicket(ticketId));
    }

    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<Resource> download(
            @PathVariable Long ticketId,
            @PathVariable Long attachmentId) {
        AttachmentDownload download = attachmentService.download(ticketId, attachmentId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(download.originalFilename(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(download.contentType()))
                .body(download.resource());
    }
}