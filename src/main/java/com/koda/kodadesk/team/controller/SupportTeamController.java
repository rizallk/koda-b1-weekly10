package com.koda.kodadesk.team.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodadesk.team.dto.SupportTeamDto;
import com.koda.kodadesk.team.service.SupportTeamService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Support Teams", description = "Manajemen tim dukungan teknis dan keanggotaan AGENT / SUPERVISOR")
@RestController
@RequestMapping("/api/v1/support-teams")
@RequiredArgsConstructor
public class SupportTeamController {

  private final SupportTeamService supportTeamService;

  @Operation(summary = "Get Semua Support Team", description = "Menampilkan daftar seluruh support team yang terdaftar.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Daftar support team berhasil diambil"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping
  public ResponseEntity<List<SupportTeamDto.Response>> findAll() {
    return ResponseEntity.ok(supportTeamService.findAll());
  }

  @Operation(summary = "Get Detail Support Team by ID")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Support team ditemukan"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Support team tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping("/{id}")
  public ResponseEntity<SupportTeamDto.Response> findById(
      @Parameter(description = "ID support team", example = "1") @PathVariable Long id) {
    return ResponseEntity.ok(supportTeamService.findById(id));
  }

  @Operation(summary = "Buat Support Team Baru", description = "Membuat unit support team baru (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Support team berhasil dibuat"),
      @ApiResponse(responseCode = "400", description = "Data input tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Kode support team sudah digunakan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SupportTeamDto.Response> create(@Valid @RequestBody SupportTeamDto.CreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(supportTeamService.create(request));
  }

  @Operation(summary = "Update Support Team", description = "Memperbarui kode, nama, dan deskripsi support team (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Support team berhasil diperbarui"),
      @ApiResponse(responseCode = "400", description = "Data input tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Support team tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Kode support team sudah digunakan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PutMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SupportTeamDto.Response> update(
      @Parameter(description = "ID support team", example = "1") @PathVariable Long id,
      @Valid @RequestBody SupportTeamDto.UpdateRequest request) {
    return ResponseEntity.ok(supportTeamService.update(id, request));
  }

  @Operation(summary = "Update Status Aktif Support Team", description = "Mengaktifkan atau menonaktifkan support team (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Status support team berhasil diperbarui"),
      @ApiResponse(responseCode = "400", description = "Payload status tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Support team tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PatchMapping("/{id}/status")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SupportTeamDto.Response> updateStatus(
      @Parameter(description = "ID support team", example = "1") @PathVariable Long id,
      @Valid @RequestBody SupportTeamDto.StatusRequest request) {
    return ResponseEntity.ok(supportTeamService.updateStatus(id, request));
  }

  @Operation(summary = "Hapus Support Team", description = "Menghapus support team yang tidak memiliki kategori, tiket, maupun anggota tim terkait (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Support team berhasil dihapus"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Support team tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Support team masih terkait dengan kategori, tiket, atau anggota tim", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<Void> delete(
      @Parameter(description = "ID support team", example = "3") @PathVariable Long id) {
    supportTeamService.delete(id);
    return ResponseEntity.noContent().build();
  }

  @Operation(summary = "Get Anggota Support Team", description = "Menampilkan daftar anggota beserta peran tim (AGENT / SUPERVISOR) pada support team tertentu.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Daftar anggota tim berhasil diambil"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Support team tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping("/{id}/members")
  public ResponseEntity<List<SupportTeamDto.MemberResponse>> findMembers(
      @Parameter(description = "ID support team", example = "1") @PathVariable Long id) {
    return ResponseEntity.ok(supportTeamService.findMembers(id));
  }

  @Operation(summary = "Tambah Anggota ke Support Team", description = "Menambahkan user aktif sebagai AGENT atau SUPERVISOR pada support team (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Anggota berhasil ditambahkan ke support team"),
      @ApiResponse(responseCode = "400", description = "Input tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Support team atau user tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Tim/user nonaktif atau user sudah terdaftar di tim ini", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping("/{id}/members")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SupportTeamDto.MemberResponse> addMember(
      @Parameter(description = "ID support team", example = "1") @PathVariable Long id,
      @Valid @RequestBody SupportTeamDto.AddMemberRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(supportTeamService.addMember(id, request));
  }

  @Operation(summary = "Update Peran & Status Anggota Tim", description = "Mengubah memberRole (AGENT / SUPERVISOR) atau status aktif anggota pada support team (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Keanggotaan tim berhasil diperbarui"),
      @ApiResponse(responseCode = "400", description = "Input tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Anggota tim tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Tidak dapat mengaktifkan anggota karena support team atau akun user sedang nonaktif", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PutMapping("/{id}/members/{userId}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SupportTeamDto.MemberResponse> updateMember(
      @Parameter(description = "ID support team", example = "1") @PathVariable Long id,
      @Parameter(description = "ID user anggota tim", example = "4") @PathVariable Long userId,
      @Valid @RequestBody SupportTeamDto.UpdateMemberRequest request) {
    return ResponseEntity.ok(supportTeamService.updateMember(id, userId, request));
  }
}