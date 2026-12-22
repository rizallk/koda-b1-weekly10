package com.koda.kodadesk.category.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.koda.kodadesk.category.model.Category;

import jakarta.persistence.LockModeType;

public interface CategoryRepository extends JpaRepository<Category, Long> {

  @EntityGraph(attributePaths = "supportTeam")
  List<Category> findAllByOrderByIdAsc();

  @EntityGraph(attributePaths = "supportTeam")
  List<Category> findAllByIsActiveOrderByNameAsc(boolean isActive);

  @EntityGraph(attributePaths = "supportTeam")
  Optional<Category> findWithSupportTeamById(Long id);

  @Lock(LockModeType.PESSIMISTIC_READ)
  @Query("SELECT c FROM Category c JOIN FETCH c.supportTeam WHERE c.id = :id")
  Optional<Category> findWithSupportTeamForShareById(@Param("id") Long id);

  boolean existsByCode(String code);

  boolean existsByCodeAndIdNot(String code, Long id);

  boolean existsBySupportTeamId(Long supportTeamId);
}