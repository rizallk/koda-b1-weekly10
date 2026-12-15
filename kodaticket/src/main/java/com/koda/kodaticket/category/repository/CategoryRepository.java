package com.koda.kodaticket.category.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodaticket.category.model.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {
  // Optional<Category> findById(long id);

  // ConcurrentMap<Long, Category> findAll();

  // Category create(Category ticket);

  // Optional<Category> update(Category ticket);

  // boolean deleteById(long id);
}
