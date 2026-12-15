package com.koda.kodaticket.ticket.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.koda.kodaticket.ticket.model.Ticket;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

        @EntityGraph(attributePaths = { "requester", "category", "supportTeam", "assignee" })
        Optional<Ticket> findWithDetailsById(Long id);

        @Override
        @EntityGraph(attributePaths = { "requester", "category", "supportTeam", "assignee" })
        Page<Ticket> findAll(Specification<Ticket> spec, Pageable pageable);

        @Override
        @EntityGraph(attributePaths = { "requester", "category", "supportTeam", "assignee" })
        List<Ticket> findAll(Specification<Ticket> spec);

        boolean existsByCategoryId(Long categoryId);

        boolean existsBySupportTeamId(Long supportTeamId);

        boolean existsByRequesterIdOrAssigneeId(Long requesterId, Long assigneeId);

        @Query("SELECT t.status AS status, COUNT(t.id) AS total FROM Ticket t WHERE t.requester.id = :requesterId GROUP BY t.status")
        List<StatusCountProjection> countByStatusForRequester(@Param("requesterId") Long requesterId);

        @Query("SELECT t.status AS status, COUNT(t.id) AS total FROM Ticket t WHERE t.assignee.id = :assigneeId GROUP BY t.status")
        List<StatusCountProjection> countByStatusForAssignee(@Param("assigneeId") Long assigneeId);

        @Query("SELECT t.status AS status, COUNT(t.id) AS total FROM Ticket t WHERE t.supportTeam.id IN :teamIds GROUP BY t.status")
        List<StatusCountProjection> countByStatusForTeams(@Param("teamIds") List<Long> teamIds);

        @Query("SELECT t.status AS status, COUNT(t.id) AS total FROM Ticket t GROUP BY t.status")
        List<StatusCountProjection> countAllByStatus();

        interface StatusCountProjection {
                Ticket.TicketStatus getStatus();

                Long getTotal();
        }
}