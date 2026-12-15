package com.koda.kodaticket.team.dto;

import java.time.OffsetDateTime;

import com.koda.kodaticket.team.model.SupportTeam;
import com.koda.kodaticket.team.model.SupportTeamMember;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class SupportTeamDto {

  private SupportTeamDto() {
  }

  public record CreateRequest(
      @NotBlank @Size(max = 50) String code,
      @NotBlank @Size(max = 100) String name,
      String description) {
  }

  public record UpdateRequest(
      @NotBlank @Size(max = 50) String code,
      @NotBlank @Size(max = 100) String name,
      String description) {
  }

  public record StatusRequest(
      @NotNull Boolean isActive) {
  }

  public record AddMemberRequest(
      @NotNull Long userId,
      @NotNull SupportTeamMember.MemberRole memberRole) {
  }

  public record UpdateMemberRequest(
      @NotNull SupportTeamMember.MemberRole memberRole,
      @NotNull Boolean isActive) {
  }

  public record Response(
      Long id,
      String code,
      String name,
      String description,
      Boolean isActive,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt) {
    public static Response from(SupportTeam team) {
      return new Response(
          team.getId(),
          team.getCode(),
          team.getName(),
          team.getDescription(),
          team.getIsActive(),
          team.getCreatedAt(),
          team.getUpdatedAt());
    }
  }

  public record MemberResponse(
      Long id,
      Long supportTeamId,
      String supportTeamCode,
      Long userId,
      String username,
      String fullName,
      String email,
      SupportTeamMember.MemberRole memberRole,
      Boolean isActive,
      OffsetDateTime joinedAt,
      OffsetDateTime updatedAt) {
    public static MemberResponse from(SupportTeamMember member) {
      return new MemberResponse(
          member.getId(),
          member.getSupportTeam().getId(),
          member.getSupportTeam().getCode(),
          member.getUser().getId(),
          member.getUser().getUsername(),
          member.getUser().getFullName(),
          member.getUser().getEmail(),
          member.getMemberRole(),
          member.getIsActive(),
          member.getJoinedAt(),
          member.getUpdatedAt());
    }
  }
}