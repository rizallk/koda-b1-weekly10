package com.koda.kodadesk.user.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodadesk.user.dto.AuthDto;
import com.koda.kodadesk.user.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Authentication", description = "Registrasi pengguna baru, login JWT, dan profil pengguna aktif")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

  private final AuthService authService;

  @Operation(summary = "Register Pengguna Baru", description = "Mendaftarkan akun baru dan otomatis memberikan role default REQUESTER.")
  @SecurityRequirements
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Registrasi berhasil"),
      @ApiResponse(responseCode = "400", description = "Input validasi tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Role default REQUESTER tidak ditemukan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "409", description = "Username, email, atau nomor pegawai sudah terdaftar", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping("/register")
  public ResponseEntity<AuthDto.UserSummary> register(@Valid @RequestBody AuthDto.RegisterRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
  }

  @Operation(summary = "Login & Dapatkan JWT Token", description = "Autentikasi menggunakan username atau email untuk memperoleh Bearer JWT accessToken.")
  @SecurityRequirements
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Login berhasil"),
      @ApiResponse(responseCode = "400", description = "Payload login tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "401", description = "Kredensial salah atau akun tidak aktif", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PostMapping("/login")
  public ResponseEntity<AuthDto.TokenResponse> login(@Valid @RequestBody AuthDto.LoginRequest request) {
    return ResponseEntity.ok(authService.login(request));
  }

  @Operation(summary = "Get Profil Pengguna Saat Ini", description = "Mengambil ringkasan profil dan daftar role milik pengguna yang sedang terautentikasi.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Profil pengguna ditemukan"),
      @ApiResponse(responseCode = "401", description = "Token JWT tidak ada atau tidak valid", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "403", description = "Akun pengguna dinonaktifkan", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping("/me")
  public ResponseEntity<AuthDto.UserSummary> getCurrentUser() {
    return ResponseEntity.ok(authService.getCurrentUserProfile());
  }
}