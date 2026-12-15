package com.koda.kodaticket.user.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodaticket.user.model.User;

public interface UserRepository extends JpaRepository<User, Long> {

  @EntityGraph(attributePaths = "roles")
  Optional<User> findByUsername(String username);

  @EntityGraph(attributePaths = "roles")
  Optional<User> findByEmail(String email);

  @EntityGraph(attributePaths = "roles")
  Optional<User> findWithRolesById(Long id);

  @EntityGraph(attributePaths = "roles")
  List<User> findAllByOrderByIdAsc();

  boolean existsByUsername(String username);

  boolean existsByEmail(String email);

  boolean existsByEmployeeNumber(String employeeNumber);
}