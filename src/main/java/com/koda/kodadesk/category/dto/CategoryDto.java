package com.koda.kodadesk.category.dto;

import java.time.OffsetDateTime;

import com.koda.kodadesk.category.model.Category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class CategoryDto {

    private CategoryDto() {
    }

    public record CreateRequest(
            @NotNull Long supportTeamId,
            @NotBlank @Size(max = 50) String code,
            @NotBlank @Size(max = 100) String name,
            String description) {
    }

    public record UpdateRequest(
            @NotNull Long supportTeamId,
            @NotBlank @Size(max = 50) String code,
            @NotBlank @Size(max = 100) String name,
            String description) {
    }

    public record StatusRequest(
            @NotNull Boolean isActive) {
    }

    public record Response(
            Long id,
            Long supportTeamId,
            String supportTeamCode,
            String supportTeamName,
            String code,
            String name,
            String description,
            Boolean isActive,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt) {
        public static Response from(Category category) {
            return new Response(
                    category.getId(),
                    category.getSupportTeam().getId(),
                    category.getSupportTeam().getCode(),
                    category.getSupportTeam().getName(),
                    category.getCode(),
                    category.getName(),
                    category.getDescription(),
                    category.getIsActive(),
                    category.getCreatedAt(),
                    category.getUpdatedAt());
        }
    }
}