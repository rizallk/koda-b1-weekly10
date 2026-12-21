package com.koda.kodadesk.user.dto;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import com.koda.kodadesk.user.model.Role;
import com.koda.kodadesk.user.model.User;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public final class UserDto {

  private UserDto() {
  }

  public record UpdateRolesRequest(
      @NotEmpty Set<Role.RoleCode> roles) {
  }

  public record UpdateStatusRequest(
      @NotNull Boolean isActive) {
  }

  public record Response(
      Long id,
      String username,
      String employeeNumber,
      String fullName,
      String email,
      String phone,
      Boolean isActive,
      Set<String> roles,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt) {
    public static Response from(User user) {
      return new Response(
          user.getId(),
          user.getUsername(),
          user.getEmployeeNumber(),
          user.getFullName(),
          user.getEmail(),
          user.getPhone(),
          user.getIsActive(),
          user.getRoles().stream()
              .map(role -> role.getCode().name())
              .collect(Collectors.toUnmodifiableSet()),
          user.getCreatedAt(),
          user.getUpdatedAt());
    }
  }
}