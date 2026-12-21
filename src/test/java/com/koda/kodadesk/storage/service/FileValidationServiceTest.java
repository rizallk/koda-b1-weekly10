package com.koda.kodadesk.storage.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.tika.Tika;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.koda.kodadesk.storage.config.FileStorageProperties;
import com.koda.kodadesk.storage.exception.AttachmentException;
import com.koda.kodadesk.storage.model.AllowedFileType;

class FileValidationServiceTest {

  private final FileValidationService service = new FileValidationService(
      new FileStorageProperties("./target/test-storage", 5_242_880L),
      new Tika());

  @Test
  @DisplayName("Menolak ekstensi berbahaya dan filename path traversal")
  void validateRequest_RejectsInvalidExtensionAndTraversal() {
    var exe = new MockMultipartFile("file", "malware.exe", "application/octet-stream", new byte[] { 1, 2 });
    var traversal = new MockMultipartFile("file", "../secret.png", "image/png", new byte[] { 1, 2 });

    assertThatThrownBy(() -> service.validateRequest(exe)).isInstanceOf(AttachmentException.class);
    assertThatThrownBy(() -> service.validateRequest(traversal)).isInstanceOf(AttachmentException.class);
  }

  @Test
  @DisplayName("Menolak PNG palsu berdasarkan magic bytes melalui Apache Tika")
  void validateContent_RejectsSpoofedPng(@TempDir Path tempDir) throws Exception {
    Path fakePng = tempDir.resolve("fake.png");
    Files.writeString(fakePng, "bukan file gambar PNG asli", StandardCharsets.UTF_8);

    assertThatThrownBy(() -> service.validateContent(fakePng, AllowedFileType.PNG))
        .isInstanceOf(AttachmentException.class);
  }

  @Test
  @DisplayName("Menerima PNG valid 1x1 pixel")
  void validateContent_AcceptsValidPng(@TempDir Path tempDir) throws Exception {
    byte[] validPng = new byte[] {
        (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
        0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
        0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, (byte) 0xC4, (byte) 0x89,
        0x00, 0x00, 0x00, 0x0A, 0x49, 0x44, 0x41, 0x54,
        0x78, (byte) 0x9C, 0x63, 0x00, 0x01, 0x00, 0x00, 0x05, 0x00, 0x01,
        0x0D, 0x0A, 0x2D, (byte) 0xB4,
        0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44,
        (byte) 0xAE, 0x42, 0x60, (byte) 0x82
    };
    var multipart = new MockMultipartFile("file", "valid.png", "image/png", validPng);
    assertThat(service.validateRequest(multipart)).isEqualTo(AllowedFileType.PNG);

    Path pngPath = tempDir.resolve("valid.png");
    Files.write(pngPath, validPng);
    service.validateContent(pngPath, AllowedFileType.PNG);
  }
}