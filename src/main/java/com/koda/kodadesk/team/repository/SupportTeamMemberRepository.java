package com.koda.kodadesk.team.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodadesk.team.model.SupportTeamMember;

public interface SupportTeamMemberRepository extends JpaRepository<SupportTeamMember, Long> {

  @EntityGraph(attributePaths = { "user", "supportTeam" })
  List<SupportTeamMember> findAllBySupportTeamIdOrderByIdAsc(Long supportTeamId);

  @EntityGraph(attributePaths = { "user", "supportTeam" })
  Optional<SupportTeamMember> findBySupportTeamIdAndUserId(Long supportTeamId, Long userId);

  boolean existsBySupportTeamIdAndUserId(Long supportTeamId, Long userId);

  boolean existsBySupportTeamIdAndUserIdAndIsActiveTrue(Long supportTeamId, Long userId);

  boolean existsBySupportTeamId(Long supportTeamId);

  boolean existsByUserId(Long userId);

  boolean existsBySupportTeamIdAndUserIdAndMemberRoleAndIsActiveTrue(
      Long supportTeamId,
      Long userId,
      SupportTeamMember.MemberRole memberRole);

  List<SupportTeamMember> findAllByUserIdAndIsActiveTrue(Long userId);
}