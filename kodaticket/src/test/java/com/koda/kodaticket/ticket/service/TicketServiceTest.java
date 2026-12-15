package com.koda.kodaticket.ticket.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.category.repository.CategoryRepository;
import com.koda.kodaticket.ticket.config.TicketProperties;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.ticket.repository.TicketRepository;

@ExtendWith(MockitoExtension.class)
public class TicketServiceTest {
  @Mock
  private TicketRepository ticketRepository;

  @Mock
  private CategoryRepository categoryRepository;

  private TicketService service;

  @BeforeEach
  void setup() {
    TicketProperties properties = new TicketProperties(10);
    service = new TicketService(ticketRepository, categoryRepository, properties);
  }

  private Ticket sampleTicket() {
    Category category = new Category("BILLING", "Kategori tagihan dan pembayaran");
    ReflectionTestUtils.setField(category, "id", 1L);

    Ticket ticket = new Ticket(
        category,
        "TKT-2026-004",
        "Tagihan bulanan terpotong dua kali",
        "Pembayaran otomatis melalui virtual account tercatat ganda pada mutasi bulan ini.",
        "Dewi Lestari",
        Ticket.Priority.HIGH,
        Ticket.Status.CLOSED);
    ReflectionTestUtils.setField(ticket, "id", 4L);

    return ticket;
  }

  @Test
  void shouldReturnTicketWhenIdExists() {
    // Arrange
    Ticket ticket = sampleTicket();
    when(ticketRepository.findWithCategoryById(4L))
        .thenReturn(Optional.of(ticket));

    // Act
    Optional<Ticket> result = service.findById(4L);

    // Assert
    assertTrue(result.isPresent());
    assertEquals(ticket, result.orElseThrow());
    assertEquals("BILLING", result.orElseThrow().getCategory().getName());

    verify(ticketRepository).findWithCategoryById(4L);
  }

  // Ticket NOT FOUND
  @Test
  void shouldReturnEmptyWhenTicketDoesNotExists() {
    // Arrange
    when(ticketRepository.findWithCategoryById(999L))
        .thenReturn(Optional.empty());

    // Act
    Optional<Ticket> result = service.findById(999L);

    // Assert
    assertTrue(result.isEmpty());
    verify(ticketRepository).findWithCategoryById(999L);
  }
}