package com.koda.kodadesk.category.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodadesk.category.dto.CategoryDto;
import com.koda.kodadesk.category.exception.CategoryNotFoundException;
import com.koda.kodadesk.category.exception.CategoryRuleViolationException;
import com.koda.kodadesk.category.model.Category;
import com.koda.kodadesk.category.repository.CategoryRepository;
import com.koda.kodadesk.team.exception.SupportTeamNotFoundException;
import com.koda.kodadesk.team.model.SupportTeam;
import com.koda.kodadesk.team.repository.SupportTeamRepository;
import com.koda.kodadesk.ticket.repository.TicketRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CategoryService {

  private final CategoryRepository categoryRepository;
  private final SupportTeamRepository supportTeamRepository;
  private final TicketRepository ticketRepository;

  @Transactional(readOnly = true)
  public List<CategoryDto.Response> findAll(Boolean isActive) {
    List<Category> categories = (isActive == null)
        ? categoryRepository.findAllByOrderByIdAsc()
        : categoryRepository.findAllByIsActiveOrderByNameAsc(isActive);
    return categories.stream().map(CategoryDto.Response::from).toList();
  }

  @Transactional(readOnly = true)
  public CategoryDto.Response findById(Long id) {
    Category category = categoryRepository.findWithSupportTeamById(id)
        .orElseThrow(() -> new CategoryNotFoundException("Kategori dengan ID " + id + " tidak ditemukan"));
    return CategoryDto.Response.from(category);
  }

  @Transactional
  public CategoryDto.Response create(CategoryDto.CreateRequest request) {
    String normalizedCode = request.code().trim().toUpperCase();
    if (categoryRepository.existsByCode(normalizedCode)) {
      throw new CategoryRuleViolationException("Kode kategori sudah digunakan: " + normalizedCode);
    }

    SupportTeam team = resolveActiveSupportTeam(request.supportTeamId());
    Category category = Category.builder()
        .supportTeam(team)
        .code(normalizedCode)
        .name(request.name().trim())
        .description(request.description())
        .isActive(true)
        .build();

    return CategoryDto.Response.from(categoryRepository.save(category));
  }

  @Transactional
  public CategoryDto.Response update(Long id, CategoryDto.UpdateRequest request) {
    Category category = categoryRepository.findWithSupportTeamById(id)
        .orElseThrow(() -> new CategoryNotFoundException("Kategori dengan ID " + id + " tidak ditemukan"));

    String normalizedCode = request.code().trim().toUpperCase();
    if (categoryRepository.existsByCodeAndIdNot(normalizedCode, id)) {
      throw new CategoryRuleViolationException("Kode kategori sudah digunakan: " + normalizedCode);
    }

    SupportTeam team = resolveActiveSupportTeam(request.supportTeamId());
    category.setSupportTeam(team);
    category.setCode(normalizedCode);
    category.setName(request.name().trim());
    category.setDescription(request.description());

    return CategoryDto.Response.from(categoryRepository.save(category));
  }

  @Transactional
  public CategoryDto.Response updateStatus(Long id, CategoryDto.StatusRequest request) {
    Category category = categoryRepository.findWithSupportTeamById(id)
        .orElseThrow(() -> new CategoryNotFoundException("Kategori dengan ID " + id + " tidak ditemukan"));
    category.setIsActive(request.isActive());
    return CategoryDto.Response.from(categoryRepository.save(category));
  }

  @Transactional
  public void delete(Long id) {
    Category category = categoryRepository.findById(id)
        .orElseThrow(() -> new CategoryNotFoundException("Kategori dengan ID " + id + " tidak ditemukan"));

    if (ticketRepository.existsByCategoryId(id)) {
      throw new CategoryRuleViolationException("Kategori tidak dapat dihapus karena masih memiliki tiket terkait");
    }
    categoryRepository.delete(category);
  }

  private SupportTeam resolveActiveSupportTeam(Long supportTeamId) {
    SupportTeam team = supportTeamRepository.findById(supportTeamId)
        .orElseThrow(
            () -> new SupportTeamNotFoundException("Support team dengan ID " + supportTeamId + " tidak ditemukan"));
    if (!Boolean.TRUE.equals(team.getIsActive())) {
      throw new CategoryRuleViolationException("Support team tujuan sedang tidak aktif");
    }
    return team;
  }
}