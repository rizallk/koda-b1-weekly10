package com.koda.kodaticket.user.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodaticket.user.model.Role;

public interface RoleRepository extends JpaRepository<Role, Long> {
  Optional<Role> findByCode(Role.RoleCode code);
};
