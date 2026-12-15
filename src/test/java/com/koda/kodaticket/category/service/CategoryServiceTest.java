package com.koda.kodaticket.category.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.koda.kodaticket.category.dto.CategoryDto;
import com.koda.kodaticket.category.exception.CategoryRuleViolationException;
import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.category.repository.CategoryRepository;
import com.koda.kodaticket.support.TestDataFactory;
import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.team.repository.SupportTeamRepository;
import com.koda.kodaticket.ticket.repository.TicketRepository;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

  @Mock
  private CategoryRepository categoryRepository;
  @Mock
  private SupportTeamRepository supportTeamRepository;
  @Mock
  private TicketRepository ticketRepository;

  @InjectMocks
  private CategoryService categoryService;

  @Test
  @DisplayName("Create Category: berhasil menghubungkan Category ke SupportTeam aktif untuk automatic routing")
  void createCategory_WithActiveSupportTeam_ShouldSucceed() {
    SupportTeam itSupport = TestDataFactory.supportTeam(10L, "IT_SUPPORT", "IT Support", true);
    when(supportTeamRepository.findById(10L)).thenReturn(Optional.of(itSupport));
    when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> {
      Category c = inv.getArgument(0);
      c.setId(100L);
      return c;
    });

    var request = new CategoryDto.CreateRequest(
        10L,
        "CAT-HW",
        "Hardware",
        "Perangkat keras kantor");
    var response = categoryService.create(request);

    assertThat(response.id()).isEqualTo(100L);
    assertThat(response.supportTeamId()).isEqualTo(10L);
  }

  @Test
  @DisplayName("Create Category: menolak jika target SupportTeam tidak aktif")
  void createCategory_WhenSupportTeamInactive_ShouldThrowRuleViolation() {
    SupportTeam inactiveTeam = TestDataFactory.supportTeam(10L, "LEGACY_TEAM", "Legacy Team", false);
    when(supportTeamRepository.findById(10L)).thenReturn(Optional.of(inactiveTeam));

    var request = new CategoryDto.CreateRequest(
        10L,
        "CAT-HW",
        "Hardware",
        "Perangkat keras kantor");

    assertThatThrownBy(() -> categoryService.create(request))
        .isInstanceOf(CategoryRuleViolationException.class);
    verify(categoryRepository, never()).save(any());
  }

  @Test
  @DisplayName("Delete Category: menolak penghapusan kategori yang masih digunakan oleh ticket")
  void deleteCategory_WhenUsedByTickets_ShouldThrowRuleViolation() {
    SupportTeam itSupport = TestDataFactory.supportTeam(10L, "IT_SUPPORT", "IT Support", true);
    Category category = TestDataFactory.category(100L, "CAT-HW", "Hardware", itSupport, true);

    when(categoryRepository.findById(100L)).thenReturn(Optional.of(category));
    when(ticketRepository.existsByCategoryId(100L)).thenReturn(true);

    assertThatThrownBy(() -> categoryService.delete(100L))
        .isInstanceOf(CategoryRuleViolationException.class);
    verify(categoryRepository, never()).delete(any());
  }
}