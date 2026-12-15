package com.koda.kodaticket.ticket.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.koda.kodaticket.ticket.model.Ticket;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    @EntityGraph(attributePaths = "category")
    Optional<Ticket> findWithCategoryById(Long id);

    @EntityGraph(attributePaths = "category")
    List<Ticket> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "category")
    List<Ticket> findByIdGreaterThanOrderByIdAsc(Long afterId, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    List<Ticket> findByCategoryIdAndIdGreaterThanOrderByIdAsc(
            Long categoryId, Long afterId, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    List<Ticket> findByTitleContainingIgnoreCaseAndIdGreaterThanOrderByIdAsc(
            String title, Long afterId, Pageable pageable);

    boolean existsByTicketNumberIgnoreCase(String ticketNumber);

    boolean existsByTicketNumberIgnoreCaseAndIdNot(String ticketNumber, Long id);

    boolean existsByCategoryId(Long categoryId);
}