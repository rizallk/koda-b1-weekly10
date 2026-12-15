package com.koda.kodaticket.team.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodaticket.team.dto.SupportTeamDto;
import com.koda.kodaticket.team.service.SupportTeamService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/support-teams")
@RequiredArgsConstructor
public class SupportTeamController {

  private final SupportTeamService supportTeamService;

  @GetMapping
  public ResponseEntity<List<SupportTeamDto.Response>> findAll() {
    return ResponseEntity.ok(supportTeamService.findAll());
  }

  @GetMapping("/{id}")
  public ResponseEntity<SupportTeamDto.Response> findById(@PathVariable Long id) {
    return ResponseEntity.ok(supportTeamService.findById(id));
  }

  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SupportTeamDto.Response> create(@Valid @RequestBody SupportTeamDto.CreateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(supportTeamService.create(request));
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SupportTeamDto.Response> update(
      @PathVariable Long id,
      @Valid @RequestBody SupportTeamDto.UpdateRequest request) {
    return ResponseEntity.ok(supportTeamService.update(id, request));
  }

  @PatchMapping("/{id}/status")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SupportTeamDto.Response> updateStatus(
      @PathVariable Long id,
      @Valid @RequestBody SupportTeamDto.StatusRequest request) {
    return ResponseEntity.ok(supportTeamService.updateStatus(id, request));
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    supportTeamService.delete(id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}/members")
  public ResponseEntity<List<SupportTeamDto.MemberResponse>> findMembers(@PathVariable Long id) {
    return ResponseEntity.ok(supportTeamService.findMembers(id));
  }

  @PostMapping("/{id}/members")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SupportTeamDto.MemberResponse> addMember(
      @PathVariable Long id,
      @Valid @RequestBody SupportTeamDto.AddMemberRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(supportTeamService.addMember(id, request));
  }

  @PutMapping("/{id}/members/{userId}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SupportTeamDto.MemberResponse> updateMember(
      @PathVariable Long id,
      @PathVariable Long userId,
      @Valid @RequestBody SupportTeamDto.UpdateMemberRequest request) {
    return ResponseEntity.ok(supportTeamService.updateMember(id, userId, request));
  }
}