package com.koda.kodaticket.user.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.koda.kodaticket.user.dto.UserDto;
import com.koda.kodaticket.user.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserController {

  private final UserService userService;

  @GetMapping
  public ResponseEntity<List<UserDto.Response>> findAll() {
    return ResponseEntity.ok(userService.findAll());
  }

  @GetMapping("/{id}")
  public ResponseEntity<UserDto.Response> findById(@PathVariable Long id) {
    return ResponseEntity.ok(userService.findById(id));
  }

  @PutMapping("/{id}/roles")
  public ResponseEntity<UserDto.Response> updateRoles(
      @PathVariable Long id,
      @Valid @RequestBody UserDto.UpdateRolesRequest request) {
    return ResponseEntity.ok(userService.updateRoles(id, request));
  }

  @PatchMapping("/{id}/status")
  public ResponseEntity<UserDto.Response> updateStatus(
      @PathVariable Long id,
      @Valid @RequestBody UserDto.UpdateStatusRequest request) {
    return ResponseEntity.ok(userService.updateStatus(id, request));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    userService.delete(id);
    return ResponseEntity.noContent().build();
  }
}