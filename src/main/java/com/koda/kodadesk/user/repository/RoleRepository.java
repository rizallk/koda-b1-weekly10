package com.koda.kodadesk.user.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodadesk.user.model.Role;

public interface RoleRepository extends JpaRepository<Role, Long> {
  Optional<Role> findByCode(Role.RoleCode code);
};
