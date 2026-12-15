package com.koda.kodaticket.category.service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodaticket.category.exception.InvalidCategoryRequestException;
import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.category.repository.CategoryRepository;
import com.koda.kodaticket.common.aspect.TrackExecutionTime;
import com.koda.kodaticket.ticket.repository.TicketRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CategoryService {
  private final CategoryRepository categoryRepository;
  private final TicketRepository ticketRepository;

  @TrackExecutionTime
  @Transactional(readOnly = true)
  public Optional<Category> findById(Long id) {
    validateId(id);
    return categoryRepository.findById(id);
  }

  @TrackExecutionTime
  @Transactional(readOnly = true)
  public List<Category> findAll() {
    return categoryRepository.findAll(Sort.by(Sort.Direction.ASC, Category::getId));
  }

  @TrackExecutionTime
  @Transactional
  public Category create(Category category) {
    Objects.requireNonNull(category, "Category tidak boleh null");
    validateCategoryFields(category.getName());

    Category normalizedCategory = new Category(
        normalize(category.getName()),
        normalize(category.getDescription()));

    return categoryRepository.save(normalizedCategory);
  }

  @TrackExecutionTime
  @Transactional
  public Category update(Long id, String name, String description) {
    validateId(id);
    validateCategoryFields(name);

    Category existing = categoryRepository.findById(id)
        .orElseThrow(() -> new EntityNotFoundException("Category tidak ditemukan"));

    existing.setName(normalize(name));
    existing.setDescription(normalize(description));

    return categoryRepository.save(existing);
  }

  @TrackExecutionTime
  @Transactional
  public void deleteById(Long id) {
    validateId(id);
    if (!categoryRepository.existsById(id)) {
      throw new EntityNotFoundException("Category dengan ID " + id + " tidak ditemukan");
    }
    if (ticketRepository.existsByCategoryId(id)) {
      throw new IllegalStateException("Category masih digunakan oleh tiket dan tidak dapat dihapus");
    }
    categoryRepository.deleteById(id);
  }

  // ======== Helper methods
  private void validateCategoryFields(String name) {
    if (isBlank(name)) {
      throw new IllegalArgumentException("Nama category wajib diisi");
    }
  }

  private boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private String normalize(String value) {
    return value == null ? null : value.strip();
  }

  private void validateId(Long id) {
    if (id == null || id <= 0) {
      throw new InvalidCategoryRequestException("Category ID harus lebih besar dari 0");
    }
  }
}