package com.koda.kodaticket.category.dto;

import com.koda.kodaticket.category.model.Category;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public interface CategoryDto {
  @Schema(name = "CategoryRequest")
  record request(
      @NotBlank(message = "Nama kategori wajib diisi") String name,

      String description) {

    public Category toCategory() {
      return new Category(
          name,
          description);
    }
  }

  @Schema(name = "CategoryResponse")
  record response(
      Long id,
      String name,
      String description) {

    public static response from(Category category) {
      return new response(
          category.getId(),
          category.getName(),
          category.getDescription());
    }
  }

  @Schema(name = "UpdateCategoryRequest")
  record updateRequest(
      @NotBlank(message = "Nama kategori wajib diisi") String name,

      String description) {
  }
}
