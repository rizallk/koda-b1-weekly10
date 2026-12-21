package com.koda.kodadesk.ticket.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodadesk.ticket.dto.TicketDto;
import com.koda.kodadesk.ticket.history.dto.TicketHistoryDto;
import com.koda.kodadesk.ticket.service.TicketService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Tickets", description = "Pembuatan, filter/pagination, ringkasan status, audit history, dan transisi lifecycle tiket dengan Optimistic Locking")
@RestController
@RequestMapping("/api/v1/tickets")
@RequiredArgsConstructor
public class TicketController {

  private final TicketService ticketService;

  @Operation(summary = "Buat Tiket Baru", description = "Membuat tiket baru (Khusus REQUESTER). `requester_id` diambil dari JWT, `support_team` ditentukan otomatis dari kategori, status awal `OPEN`, dan `assignee` kosong.")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Tiket berhasil dibuat"),
      @ApiResponse(responseCode = "400", description = "Payload tidak valid atau kategori/tim nonaktif", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role REQUESTER)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Kategori tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping
  @PreAuthorize("hasRole('REQUESTER')")
  public ResponseEntity<TicketDto.DetailResponse> create(@Valid @RequestBody TicketDto.CreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.create(request));
  }

  @Operation(summary = "Daftar Tiket Ter-scope dengan Filter & Pagination", description = "Menampilkan daftar tiket sesuai scope akses pengguna (ADMIN: semua, non-ADMIN: requester / assignee / anggota aktif support team) dengan filter kategori, tipe, prioritas, status, tim, assignee, kata kunci, dan rentang tanggal.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Daftar tiket berhasil diambil"),
      @ApiResponse(responseCode = "400", description = "Parameter filter tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping
  public ResponseEntity<Page<TicketDto.SummaryItem>> findAll(
      @ModelAttribute TicketDto.FilterRequest filter,
      @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
    return ResponseEntity.ok(ticketService.findAll(filter, pageable));
  }

  @Operation(summary = "Ringkasan Jumlah Tiket per Status", description = "Menampilkan agregasi jumlah tiket berdasarkan status sesuai scope peran pengguna (ADMIN: semua, SUPERVISOR: tim aktif, AGENT: assigned, REQUESTER: tiket miliknya).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Ringkasan tiket berhasil diambil"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping("/summary")
  public ResponseEntity<TicketDto.StatusSummaryResponse> getStatusSummary() {
    return ResponseEntity.ok(ticketService.getStatusSummary());
  }

  @Operation(summary = "Get Detail Tiket by ID", description = "Mengambil detail lengkap tiket termasuk `version` terbaru untuk Optimistic Locking (dibatasi hak akses kepemilikan/tim).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Tiket ditemukan"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Tidak memiliki hak akses ke tiket ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Tiket tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping("/{id}")
  public ResponseEntity<TicketDto.DetailResponse> findById(
      @Parameter(description = "ID tiket", example = "1") @PathVariable Long id) {
    return ResponseEntity.ok(ticketService.findById(id));
  }

  @Operation(summary = "Get Audit History Tiket", description = "Menampilkan kronologi perubahan status, assignment, dan penyelesaian tiket (read-only).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Riwayat tiket berhasil diambil"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Tidak memiliki hak akses ke tiket ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Tiket tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping("/{id}/histories")
  public ResponseEntity<List<TicketHistoryDto.Response>> getHistories(
      @Parameter(description = "ID tiket", example = "1") @PathVariable Long id) {
    return ResponseEntity.ok(ticketService.getHistories(id));
  }

  @Operation(summary = "Assign / Reassign Tiket", description = "Menugaskan atau mengganti agent aktif (memiliki role AGENT dan memberRole AGENT) pada support team tiket (Khusus SUPERVISOR tim terkait). Hanya valid saat status `OPEN` dan status tetap `OPEN`. Wajib menyertakan `version` terbaru.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Tiket berhasil ditugaskan"),
      @ApiResponse(responseCode = "400", description = "Status bukan OPEN, version kosong, atau target agent tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Bukan SUPERVISOR aktif pada support team tiket ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Tiket atau agent tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Konflik konkurensi (version stale / lost update)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping("/{id}/assign")
  @PreAuthorize("hasRole('SUPERVISOR')")
  public ResponseEntity<TicketDto.DetailResponse> assign(
      @Parameter(description = "ID tiket", example = "1") @PathVariable Long id,
      @Valid @RequestBody TicketDto.AssignRequest request) {
    return ResponseEntity.ok(ticketService.assign(id, request));
  }

  @Operation(summary = "Start Working", description = "Memulai pengerjaan tiket (`OPEN -> IN_PROGRESS`). Khusus AGENT yang ditugaskan. Wajib menyertakan `version` terbaru.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Status berubah menjadi IN_PROGRESS"),
      @ApiResponse(responseCode = "400", description = "Transisi tidak valid atau version kosong", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Bukan agent yang ditugaskan pada tiket ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Tiket tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Konflik konkurensi (version stale)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping("/{id}/start")
  @PreAuthorize("hasRole('AGENT')")
  public ResponseEntity<TicketDto.DetailResponse> startWorking(
      @Parameter(description = "ID tiket", example = "1") @PathVariable Long id,
      @Valid @RequestBody TicketDto.VersionedActionRequest request) {
    return ResponseEntity.ok(ticketService.startWorking(id, request));
  }

  @Operation(summary = "Hold Tiket", description = "Menahan pengerjaan tiket (`IN_PROGRESS -> PENDING`) dengan `pendingReason` wajib. Khusus AGENT yang ditugaskan. Wajib menyertakan `version` terbaru.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Status berubah menjadi PENDING"),
      @ApiResponse(responseCode = "400", description = "Transisi tidak valid, pendingReason kosong, atau version kosong", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Bukan agent yang ditugaskan pada tiket ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Tiket tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Konflik konkurensi (version stale)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping("/{id}/hold")
  @PreAuthorize("hasRole('AGENT')")
  public ResponseEntity<TicketDto.DetailResponse> hold(
      @Parameter(description = "ID tiket", example = "1") @PathVariable Long id,
      @Valid @RequestBody TicketDto.HoldRequest request) {
    return ResponseEntity.ok(ticketService.hold(id, request));
  }

  @Operation(summary = "Continue Working", description = "Melanjutkan pengerjaan tiket (`PENDING -> IN_PROGRESS`). Khusus AGENT yang ditugaskan. Wajib menyertakan `version` terbaru.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Status berubah menjadi IN_PROGRESS"),
      @ApiResponse(responseCode = "400", description = "Transisi tidak valid atau version kosong", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Bukan agent yang ditugaskan pada tiket ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Tiket tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Konflik konkurensi (version stale)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping("/{id}/continue")
  @PreAuthorize("hasRole('AGENT')")
  public ResponseEntity<TicketDto.DetailResponse> continueWorking(
      @Parameter(description = "ID tiket", example = "1") @PathVariable Long id,
      @Valid @RequestBody TicketDto.VersionedActionRequest request) {
    return ResponseEntity.ok(ticketService.continueWorking(id, request));
  }

  @Operation(summary = "Resolve Tiket", description = "Menyelesaikan pengerjaan tiket (`IN_PROGRESS -> RESOLVED`) dengan `resolutionSummary` wajib. Khusus AGENT yang ditugaskan. Wajib menyertakan `version` terbaru.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Status berubah menjadi RESOLVED"),
      @ApiResponse(responseCode = "400", description = "Transisi tidak valid, resolutionSummary kosong, atau version kosong", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Bukan agent yang ditugaskan pada tiket ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Tiket tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Konflik konkurensi (version stale)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping("/{id}/resolve")
  @PreAuthorize("hasRole('AGENT')")
  public ResponseEntity<TicketDto.DetailResponse> resolve(
      @Parameter(description = "ID tiket", example = "1") @PathVariable Long id,
      @Valid @RequestBody TicketDto.ResolveRequest request) {
    return ResponseEntity.ok(ticketService.resolve(id, request));
  }

  @Operation(summary = "Reopen Tiket", description = "Membuka kembali tiket (`RESOLVED -> IN_PROGRESS`). Khusus REQUESTER pemilik tiket. Wajib menyertakan `version` terbaru.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Status berubah menjadi IN_PROGRESS"),
      @ApiResponse(responseCode = "400", description = "Transisi tidak valid atau version kosong", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Bukan requester pemilik tiket", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Tiket tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Konflik konkurensi (version stale)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping("/{id}/reopen")
  @PreAuthorize("hasRole('REQUESTER')")
  public ResponseEntity<TicketDto.DetailResponse> reopen(
      @Parameter(description = "ID tiket", example = "1") @PathVariable Long id,
      @Valid @RequestBody TicketDto.ReopenRequest request) {
    return ResponseEntity.ok(ticketService.reopen(id, request));
  }

  @Operation(summary = "Confirm Resolution", description = "Mengonfirmasi penyelesaian tiket (`RESOLVED -> CLOSED`). Khusus REQUESTER pemilik tiket. Wajib menyertakan `version` terbaru.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Status berubah menjadi CLOSED"),
      @ApiResponse(responseCode = "400", description = "Transisi tidak valid atau version kosong", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Bukan requester pemilik tiket", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Tiket tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Konflik konkurensi (version stale)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping("/{id}/confirm")
  @PreAuthorize("hasRole('REQUESTER')")
  public ResponseEntity<TicketDto.DetailResponse> confirmResolution(
      @Parameter(description = "ID tiket", example = "1") @PathVariable Long id,
      @Valid @RequestBody TicketDto.VersionedActionRequest request) {
    return ResponseEntity.ok(ticketService.confirmResolution(id, request));
  }

  @Operation(summary = "Cancel Tiket", description = "Membatalkan tiket (`CANCELLED`) dengan `cancellationReason` wajib. Saat `OPEN`: REQUESTER pemilik atau SUPERVISOR tim. Saat `IN_PROGRESS`: khusus SUPERVISOR tim. Wajib menyertakan `version` terbaru.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Status berubah menjadi CANCELLED"),
      @ApiResponse(responseCode = "400", description = "Tiket tidak dapat dibatalkan (status selain OPEN atau IN_PROGRESS), alasan kosong, atau version kosong", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Tidak berhak membatalkan tiket pada status ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Tiket tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Konflik konkurensi (version stale)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping("/{id}/cancel")
  @PreAuthorize("hasAnyRole('REQUESTER', 'SUPERVISOR')")
  public ResponseEntity<TicketDto.DetailResponse> cancel(
      @Parameter(description = "ID tiket", example = "1") @PathVariable Long id,
      @Valid @RequestBody TicketDto.CancelRequest request) {
    return ResponseEntity.ok(ticketService.cancel(id, request));
  }
}