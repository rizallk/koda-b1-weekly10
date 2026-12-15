package com.koda.kodaticket.team.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodaticket.team.model.SupportTeam;

public interface SupportTeamRepository extends JpaRepository<SupportTeam, Long> {
  Optional<SupportTeam> findByCode(String code);

  boolean existsByCode(String code);

  boolean existsByCodeAndIdNot(String code, Long id);

  List<SupportTeam> findAllByOrderByIdAsc();

  List<SupportTeam> findAllByIsActiveTrueOrderByNameAsc();
}