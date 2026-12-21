package com.koda.kodadesk.user.controller;

import java.util.List;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodadesk.user.dto.UserDto;
import com.koda.kodadesk.user.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Users", description = "Manajemen pengguna, role, dan status aktif akun (Khusus ADMIN)")
@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserController {

  private final UserService userService;

  @Operation(summary = "Get Semua Pengguna", description = "Menampilkan seluruh pengguna terdaftar beserta role masing-masing (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Daftar pengguna berhasil diambil"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping
  public ResponseEntity<List<UserDto.Response>> findAll() {
    return ResponseEntity.ok(userService.findAll());
  }

  @Operation(summary = "Get Detail Pengguna by ID", description = "Mengambil detail pengguna berdasarkan ID (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Pengguna ditemukan"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Pengguna tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping("/{id}")
  public ResponseEntity<UserDto.Response> findById(
      @Parameter(description = "ID pengguna", example = "1") @PathVariable Long id) {
    return ResponseEntity.ok(userService.findById(id));
  }

  @Operation(summary = "Update Role Pengguna", description = "Mengganti himpunan role milik pengguna (REQUESTER, AGENT, SUPERVISOR, ADMIN). Khusus ADMIN.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Role pengguna berhasil diperbarui"),
      @ApiResponse(responseCode = "400", description = "Daftar role kosong atau tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Pengguna atau role tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PutMapping("/{id}/roles")
  public ResponseEntity<UserDto.Response> updateRoles(
      @Parameter(description = "ID pengguna", example = "4") @PathVariable Long id,
      @Valid @RequestBody UserDto.UpdateRolesRequest request) {
    return ResponseEntity.ok(userService.updateRoles(id, request));
  }

  @Operation(summary = "Update Status Aktif Pengguna", description = "Mengaktifkan atau menonaktifkan akun pengguna (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Status pengguna berhasil diperbarui"),
      @ApiResponse(responseCode = "400", description = "Payload status tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Pengguna tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PatchMapping("/{id}/status")
  public ResponseEntity<UserDto.Response> updateStatus(
      @Parameter(description = "ID pengguna", example = "4") @PathVariable Long id,
      @Valid @RequestBody UserDto.UpdateStatusRequest request) {
    return ResponseEntity.ok(userService.updateStatus(id, request));
  }

  @Operation(summary = "Hapus Pengguna", description = "Menghapus pengguna yang belum memiliki relasi tiket, komentar, lampiran, atau riwayat (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Pengguna berhasil dihapus"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Pengguna tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Pengguna tidak dapat dihapus karena masih memiliki relasi data", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @Parameter(description = "ID pengguna", example = "8") @PathVariable Long id) {
    userService.delete(id);
    return ResponseEntity.noContent().build();
  }
}