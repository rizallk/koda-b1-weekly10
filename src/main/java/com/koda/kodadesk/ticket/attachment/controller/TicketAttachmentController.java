package com.koda.kodadesk.ticket.attachment.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.koda.kodadesk.ticket.attachment.dto.TicketAttachmentDto;
import com.koda.kodadesk.ticket.attachment.model.AttachmentDownload;
import com.koda.kodadesk.ticket.attachment.service.TicketAttachmentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Ticket Attachments", description = "Upload dan download lampiran tervalidasi (ekstensi, magic bytes, struktur file, dan SHA-256) dengan kontrol akses komentar/tiket")
@RestController
@RequestMapping("/api/v1/tickets/{ticketId}/attachments")
@RequiredArgsConstructor
public class TicketAttachmentController {

	private final TicketAttachmentService attachmentService;

	@Operation(summary = "Upload Lampiran Tiket", description = "Mengunggah file lampiran pada tiket atau komentar tertentu. Memvalidasi nama file, ukuran maksimal, ekstensi yang diizinkan, serta magic bytes/struktur file sebelum disimpan di luar public resources.")
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Lampiran berhasil diunggah"),
			@ApiResponse(responseCode = "400", description = "File kosong, nama file tidak valid, struktur rusak, atau komentar tidak cocok dengan tiket", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
			@ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
			@ApiResponse(responseCode = "403", description = "Tidak memiliki akses ke tiket atau internal note", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
			@ApiResponse(responseCode = "404", description = "Tiket atau komentar tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
			@ApiResponse(responseCode = "413", description = "Ukuran file melebihi batas maksimal", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
			@ApiResponse(responseCode = "415", description = "Tipe/ekstensi file atau magic bytes tidak diizinkan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
	})
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<TicketAttachmentDto.Response> upload(
			@Parameter(description = "ID tiket", example = "1") @PathVariable Long ticketId,
			@Parameter(description = "ID komentar opsional tempat lampiran dikaitkan") @RequestParam(required = false) Long commentId,
			@Parameter(description = "File lampiran") @RequestParam("file") MultipartFile file) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(attachmentService.upload(ticketId, commentId, file));
	}

	@Operation(summary = "Get Daftar Lampiran Tiket", description = "Menampilkan metadata lampiran yang dapat diakses pada tiket. Lampiran pada internal note disembunyikan bagi pengguna di luar scope tim.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Daftar lampiran berhasil diambil"),
			@ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
			@ApiResponse(responseCode = "403", description = "Tidak memiliki hak akses ke tiket ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
			@ApiResponse(responseCode = "404", description = "Tiket tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
	})
	@GetMapping
	public ResponseEntity<List<TicketAttachmentDto.Response>> list(
			@Parameter(description = "ID tiket", example = "1") @PathVariable Long ticketId) {
		return ResponseEntity.ok(attachmentService.listByTicket(ticketId));
	}

	@Operation(summary = "Download Lampiran Tiket", description = "Mengunduh file lampiran sebagai attachment setelah memvalidasi hak akses tiket dan visibilitas komentar terkait.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "File lampiran berhasil diunduh", content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE, schema = @Schema(type = "string", format = "binary"))),
			@ApiResponse(responseCode = "400", description = "Attachment tidak terdaftar pada tiket ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
			@ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
			@ApiResponse(responseCode = "403", description = "Tidak berhak mengunduh lampiran tiket atau internal note ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
			@ApiResponse(responseCode = "404", description = "Attachment tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
	})
	@GetMapping("/{attachmentId}/download")
	public ResponseEntity<Resource> download(
			@Parameter(description = "ID tiket", example = "1") @PathVariable Long ticketId,
			@Parameter(description = "ID attachment", example = "1") @PathVariable Long attachmentId) {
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