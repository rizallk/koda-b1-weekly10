package com.koda.kodaticket.category.controller;

import java.net.URI;
import java.util.List;
import java.util.Objects;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.koda.kodaticket.category.dto.CategoryDto;
import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.category.service.CategoryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

// @CrossOrigin(origins = "http://localhost:5173")
@Tag(name = "Category", description = "Category Management API")
@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {
  private final CategoryService service;

  public CategoryController(CategoryService service) {
    this.service = Objects.requireNonNull(service);
  }

  @Operation(summary = "Get Category by ID")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Category found"),
      @ApiResponse(responseCode = "400", description = "Invalid category ID", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Category not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @GetMapping("/{id}")
  public ResponseEntity<CategoryDto.response> findById(@PathVariable long id) {
    if (id <= 0) {
      return ResponseEntity.badRequest().build();
    }

    return ResponseEntity.of(service.findById(id).map(CategoryDto.response::from));
  }

  @Operation(summary = "Get All Categories")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Categories found"),
  })
  @GetMapping("/all")
  public ResponseEntity<List<CategoryDto.response>> findAll() {
    List<CategoryDto.response> response = service.findAll().stream().map(CategoryDto.response::from).toList();
    return ResponseEntity.ok(response);
  }

  @Operation(summary = "Create Category")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Category created succesfully"),
      @ApiResponse(responseCode = "400", description = "Invalid category", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
  })
  @PostMapping
  public ResponseEntity<CategoryDto.response> create(@Valid @RequestBody CategoryDto.request request) {
    Category category = request.toCategory();
    Category createdCategory = service.create(category);

    URI location = ServletUriComponentsBuilder
        .fromCurrentRequest()
        .path("/{id}")
        .buildAndExpand(createdCategory.getId())
        .toUri();

    return ResponseEntity.created(location).body(CategoryDto.response.from(createdCategory));
  }

  @Operation(summary = "Update Category")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Category updated successfully"),
      @ApiResponse(responseCode = "400", description = "Invalid category", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
      @ApiResponse(responseCode = "404", description = "Category not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @PutMapping("/{id}")
  public ResponseEntity<CategoryDto.response> update(@PathVariable @Positive long id,
      @Valid @RequestBody CategoryDto.updateRequest req) {
    Category updatedCategory = service.update(id, req.name(), req.description());
    return ResponseEntity.ok(CategoryDto.response.from(updatedCategory));
  }

  @Operation(summary = "Delete Category")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Category deleted successfully"),
      @ApiResponse(responseCode = "404", description = "Category not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
  })
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @PathVariable @Positive long id) {
    service.deleteById(id);

    return ResponseEntity.noContent().build();
  }
}