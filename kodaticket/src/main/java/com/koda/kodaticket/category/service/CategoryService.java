package com.koda.kodaticket.category.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodaticket.category.dto.CategoryDto;
import com.koda.kodaticket.category.exception.CategoryNotFoundException;
import com.koda.kodaticket.category.exception.CategoryRuleViolationException;
import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.category.repository.CategoryRepository;
import com.koda.kodaticket.team.exception.SupportTeamNotFoundException;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.team.repository.SupportTeamRepository;
import com.koda.kodaticket.ticket.repository.TicketRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CategoryService {

  private final CategoryRepository categoryRepository;
  private final SupportTeamRepository supportTeamRepository;
  private final TicketRepository ticketRepository;

  @Transactional(readOnly = true)
  public List<CategoryDto.Response> findAll(boolean activeOnly) {
    List<Category> categories = activeOnly
        ? categoryRepository.findAllByIsActiveTrueOrderByNameAsc()
        : categoryRepository.findAllByOrderByIdAsc();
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