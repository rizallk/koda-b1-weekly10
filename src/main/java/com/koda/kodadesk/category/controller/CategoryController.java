package com.koda.kodadesk.category.controller;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodadesk.category.dto.CategoryDto;
import com.koda.kodadesk.category.service.CategoryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Categories", description = "Manajemen kategori layanan dan routing otomatis tiket ke support team")
@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

  private final CategoryService categoryService;

  @Operation(summary = "Get Semua Kategori", description = "Menampilkan seluruh kategori layanan atau hanya kategori yang aktif.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Daftar kategori berhasil diambil"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping
  public ResponseEntity<List<CategoryDto.Response>> findAll(
      @Parameter(description = "Filter hanya kategori aktif", example = "true") @RequestParam(required = false) Boolean isActive) {
    return ResponseEntity.ok(categoryService.findAll(isActive));
  }

  @Operation(summary = "Get Detail Kategori by ID", description = "Mengambil detail kategori layanan beserta support team tujuan routing.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Kategori ditemukan"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Kategori tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping("/{id}")
  public ResponseEntity<CategoryDto.Response> findById(
      @Parameter(description = "ID kategori", example = "1") @PathVariable Long id) {
    return ResponseEntity.ok(categoryService.findById(id));
  }

  @Operation(summary = "Buat Kategori Baru", description = "Membuat kategori layanan baru yang terhubung ke support team aktif (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Kategori berhasil dibuat"),
      @ApiResponse(responseCode = "400", description = "Data input tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Support team tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Kode kategori sudah digunakan atau support team nonaktif", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<CategoryDto.Response> create(@Valid @RequestBody CategoryDto.CreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.create(request));
  }

  @Operation(summary = "Update Kategori", description = "Memperbarui informasi kategori dan support team tujuan routing (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Kategori berhasil diperbarui"),
      @ApiResponse(responseCode = "400", description = "Data input tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Kategori atau support team tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Kode kategori sudah digunakan atau support team nonaktif", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PutMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<CategoryDto.Response> update(
      @Parameter(description = "ID kategori", example = "1") @PathVariable Long id,
      @Valid @RequestBody CategoryDto.UpdateRequest request) {
    return ResponseEntity.ok(categoryService.update(id, request));
  }

  @Operation(summary = "Update Status Aktif Kategori", description = "Mengaktifkan atau menonaktifkan kategori layanan (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Status kategori berhasil diperbarui"),
      @ApiResponse(responseCode = "400", description = "Payload status tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Kategori tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PatchMapping("/{id}/status")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<CategoryDto.Response> updateStatus(
      @Parameter(description = "ID kategori", example = "1") @PathVariable Long id,
      @Valid @RequestBody CategoryDto.StatusRequest request) {
    return ResponseEntity.ok(categoryService.updateStatus(id, request));
  }

  @Operation(summary = "Hapus Kategori", description = "Menghapus kategori yang belum digunakan oleh tiket mana pun (Khusus ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Kategori berhasil dihapus"),
      @ApiResponse(responseCode = "401", description = "Tidak terautentikasi", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akses ditolak (Memerlukan role ADMIN)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Kategori tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Kategori masih memiliki tiket terkait", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<Void> delete(
      @Parameter(description = "ID kategori", example = "3") @PathVariable Long id) {
    categoryService.delete(id);
    return ResponseEntity.noContent().build();
  }
}