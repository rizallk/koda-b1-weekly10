package com.koda.kodaticket.user.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodaticket.ticket.attachment.repository.AttachmentRepository;
import com.koda.kodaticket.ticket.comment.repository.TicketCommentRepository;
import com.koda.kodaticket.ticket.history.repository.TicketHistoryRepository;
import com.koda.kodaticket.ticket.repository.TicketRepository;
import com.koda.kodaticket.user.dto.UserDto;
import com.koda.kodaticket.user.exception.UserNotFoundException;
import com.koda.kodaticket.user.exception.UserRuleViolationException;
import com.koda.kodaticket.user.model.Role;
import com.koda.kodaticket.user.model.User;
import com.koda.kodaticket.user.repository.RoleRepository;
import com.koda.kodaticket.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

  private final UserRepository userRepository;
  private final RoleRepository roleRepository;
  private final TicketRepository ticketRepository;
  private final TicketCommentRepository commentRepository;
  private final AttachmentRepository attachmentRepository;
  private final TicketHistoryRepository historyRepository;

  @Transactional(readOnly = true)
  public List<UserDto.Response> findAll() {
    return userRepository.findAllByOrderByIdAsc().stream()
        .map(UserDto.Response::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public UserDto.Response findById(Long id) {
    User user = userRepository.findWithRolesById(id)
        .orElseThrow(() -> new UserNotFoundException("User dengan ID " + id + " tidak ditemukan"));
    return UserDto.Response.from(user);
  }

  @Transactional
  public UserDto.Response updateRoles(Long userId, UserDto.UpdateRolesRequest request) {
    User user = userRepository.findWithRolesById(userId)
        .orElseThrow(() -> new UserNotFoundException("User dengan ID " + userId + " tidak ditemukan"));

    Set<Role> resolvedRoles = new HashSet<>();
    for (Role.RoleCode code : request.roles()) {
      Role role = roleRepository.findByCode(code)
          .orElseThrow(() -> new UserNotFoundException("Role " + code + " tidak ditemukan"));
      resolvedRoles.add(role);
    }

    user.setRoles(resolvedRoles);
    return UserDto.Response.from(userRepository.save(user));
  }

  @Transactional
  public UserDto.Response updateStatus(Long userId, UserDto.UpdateStatusRequest request) {
    User user = userRepository.findWithRolesById(userId)
        .orElseThrow(() -> new UserNotFoundException("User dengan ID " + userId + " tidak ditemukan"));
    user.setIsActive(request.isActive());
    return UserDto.Response.from(userRepository.save(user));
  }

  @Transactional
  public void delete(Long userId) {
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new UserNotFoundException("User dengan ID " + userId + " tidak ditemukan"));

    if (ticketRepository.existsByRequesterIdOrAssigneeId(userId, userId)
        || commentRepository.existsByAuthorId(userId)
        || attachmentRepository.existsByUploadedById(userId)
        || historyRepository.existsByActorId(userId)) {
      throw new UserRuleViolationException(
          "User tidak dapat dihapus karena masih memiliki relasi tiket atau riwayat aktivitas");
    }
    userRepository.delete(user);
  }
}