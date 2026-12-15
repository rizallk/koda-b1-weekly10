package com.koda.kodaticket.category.repository;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import com.koda.kodaticket.category.model.Category;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Repository
@Primary
public class InMemoryCategoryRepository implements CategoryRepository {
  private final ConcurrentNavigableMap<Long, Category> categories = new ConcurrentSkipListMap<>(
      Map.of(
          1L, new Category(
              1L,
              "BUG",
              "Bug yang muncul dalam aplikasi"),
          2L, new Category(
              2L,
              "ACCOUNT",
              null),
          3L, new Category(
              3L,
              "FEATURE_REQUEST",
              null)));

  private final AtomicLong lastId = new AtomicLong(categories.lastKey());

  @PostConstruct
  void initSeedData() {
    log.info("Category repository initialized with {} categories", categories.size());
  }

  @PreDestroy
  public void shutdown() {
    log.info("Category repository shutting down");
  }

  @Override
  public Optional<Category> findById(long id) {
    return Optional.ofNullable(categories.get(id));
  }

  // Create
  @Override
  public Category create(Category category) {
    long id = lastId.incrementAndGet();

    Category savedCategory = new Category(
        id,
        category.name(),
        category.description());

    categories.putIfAbsent(id, savedCategory);
    return savedCategory;
  }

  @Override
  public ConcurrentMap<Long, Category> findAll() {
    return categories;
  }

  @Override
  public Optional<Category> update(Category category) {
    Objects.requireNonNull(category, "Category is required");

    Category previous = categories.replace(category.id(), category);

    return previous == null ? Optional.empty() : Optional.of(category);
  }

  @Override
  public boolean deleteById(long id) {
    return categories.remove(id) != null;
  }
}
