package com.koda.kodadesk.team.service;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.koda.kodadesk.category.repository.CategoryRepository;
import com.koda.kodadesk.team.dto.SupportTeamDto;
import com.koda.kodadesk.team.exception.SupportTeamNotFoundException;
import com.koda.kodadesk.team.exception.SupportTeamRuleViolationException;
import com.koda.kodadesk.team.model.SupportTeam;
import com.koda.kodadesk.team.model.SupportTeamMember;
import com.koda.kodadesk.team.repository.SupportTeamMemberRepository;
import com.koda.kodadesk.team.repository.SupportTeamRepository;
import com.koda.kodadesk.ticket.repository.TicketRepository;
import com.koda.kodadesk.user.exception.UserNotFoundException;
import com.koda.kodadesk.user.model.User;
import com.koda.kodadesk.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SupportTeamService {

  private final SupportTeamRepository teamRepository;
  private final SupportTeamMemberRepository memberRepository;
  private final UserRepository userRepository;
  private final CategoryRepository categoryRepository;
  private final TicketRepository ticketRepository;

  @Transactional(readOnly = true)
  public List<SupportTeamDto.Response> findAll() {
    return teamRepository.findAllByOrderByIdAsc().stream()
        .map(SupportTeamDto.Response::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public SupportTeamDto.Response findById(Long id) {
    return SupportTeamDto.Response.from(getTeamEntity(id));
  }

  @Transactional
  public SupportTeamDto.Response create(SupportTeamDto.CreateRequest request) {
    String normalizedCode = request.code().trim().toUpperCase(Locale.ROOT);
    if (teamRepository.existsByCode(normalizedCode)) {
      throw new SupportTeamRuleViolationException("Kode support team sudah digunakan: " + normalizedCode);
    }

    SupportTeam team = SupportTeam.builder()
        .code(normalizedCode)
        .name(request.name().trim())
        .description(request.description())
        .isActive(true)
        .build();

    return SupportTeamDto.Response.from(teamRepository.save(team));
  }

  @Transactional
  public SupportTeamDto.Response update(Long id, SupportTeamDto.UpdateRequest request) {
    SupportTeam team = getTeamEntity(id);
    String normalizedCode = request.code().trim().toUpperCase(Locale.ROOT);
    if (teamRepository.existsByCodeAndIdNot(normalizedCode, id)) {
      throw new SupportTeamRuleViolationException("Kode support team sudah digunakan: " + normalizedCode);
    }

    team.setCode(normalizedCode);
    team.setName(request.name().trim());
    team.setDescription(request.description());
    return SupportTeamDto.Response.from(teamRepository.save(team));
  }

  @Transactional
  public SupportTeamDto.Response updateStatus(Long id, SupportTeamDto.StatusRequest request) {
    SupportTeam team = getTeamEntity(id);
    team.setIsActive(request.isActive());
    return SupportTeamDto.Response.from(teamRepository.save(team));
  }

  @Transactional
  public void delete(Long id) {
    SupportTeam team = getTeamEntity(id);
    if (ticketRepository.existsBySupportTeamId(id)
        || categoryRepository.existsBySupportTeamId(id)
        || memberRepository.existsBySupportTeamId(id)) {
      throw new SupportTeamRuleViolationException(
          "Support team tidak dapat dihapus karena masih terhubung dengan tiket, kategori, atau anggota tim");
    }
    teamRepository.delete(team);
  }

  @Transactional(readOnly = true)
  public List<SupportTeamDto.MemberResponse> findMembers(Long teamId) {
    getTeamEntity(teamId);
    return memberRepository.findAllBySupportTeamIdOrderByIdAsc(teamId).stream()
        .map(SupportTeamDto.MemberResponse::from)
        .toList();
  }

  @Transactional
  public SupportTeamDto.MemberResponse addMember(Long teamId, SupportTeamDto.AddMemberRequest request) {
    SupportTeam team = getTeamEntity(teamId);
    if (!Boolean.TRUE.equals(team.getIsActive())) {
      throw new SupportTeamRuleViolationException("Tidak dapat menambahkan anggota ke support team yang nonaktif");
    }

    User user = userRepository.findById(request.userId())
        .orElseThrow(() -> new UserNotFoundException("User dengan ID " + request.userId() + " tidak ditemukan"));
    if (!Boolean.TRUE.equals(user.getIsActive())) {
      throw new SupportTeamRuleViolationException("User tidak aktif tidak dapat ditambahkan ke support team");
    }
    if (memberRepository.existsBySupportTeamIdAndUserId(teamId, request.userId())) {
      throw new SupportTeamRuleViolationException("User sudah terdaftar sebagai anggota support team ini");
    }

    SupportTeamMember member = SupportTeamMember.builder()
        .supportTeam(team)
        .user(user)
        .memberRole(request.memberRole())
        .isActive(true)
        .build();

    return SupportTeamDto.MemberResponse.from(memberRepository.save(member));
  }

  @Transactional
  public SupportTeamDto.MemberResponse updateMember(Long teamId, Long userId,
      SupportTeamDto.UpdateMemberRequest request) {
    SupportTeamMember member = memberRepository.findBySupportTeamIdAndUserId(teamId, userId)
        .orElseThrow(() -> new SupportTeamNotFoundException("Anggota tim tidak ditemukan"));

    if (Boolean.TRUE.equals(request.isActive())) {
      if (!Boolean.TRUE.equals(member.getSupportTeam().getIsActive())) {
        throw new SupportTeamRuleViolationException(
            "Tidak dapat mengaktifkan anggota karena support team sedang nonaktif");
      }
      if (!Boolean.TRUE.equals(member.getUser().getIsActive())) {
        throw new SupportTeamRuleViolationException(
            "Tidak dapat mengaktifkan keanggotaan karena akun user sedang nonaktif");
      }
    }

    member.setMemberRole(request.memberRole());
    member.setIsActive(request.isActive());
    return SupportTeamDto.MemberResponse.from(memberRepository.save(member));
  }

  private SupportTeam getTeamEntity(Long id) {
    return teamRepository.findById(id)
        .orElseThrow(() -> new SupportTeamNotFoundException("Support team dengan ID " + id + " tidak ditemukan"));
  }
}