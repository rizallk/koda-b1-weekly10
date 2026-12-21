package com.koda.kodadesk.category.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodadesk.category.model.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

  @EntityGraph(attributePaths = "supportTeam")
  List<Category> findAllByOrderByIdAsc();

  @EntityGraph(attributePaths = "supportTeam")
  List<Category> findAllByIsActiveOrderByNameAsc(boolean isActive);

  @EntityGraph(attributePaths = "supportTeam")
  Optional<Category> findWithSupportTeamById(Long id);

  boolean existsByCode(String code);

  boolean existsByCodeAndIdNot(String code, Long id);

  boolean existsBySupportTeamId(Long supportTeamId);
}