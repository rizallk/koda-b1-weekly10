package com.koda.kodaticket.ticket.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.koda.kodaticket.category.model.Category;
import com.koda.kodaticket.ticket.model.Ticket;
import com.koda.kodaticket.ticket.service.TicketService;

@SpringBootTest
@AutoConfigureMockMvc
public class TicketWebMvcTest {

  private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
  private static final String ALLOWED_ORIGIN = "http://localhost:5173";
  private static final String ENDPOINT = "/api/v1/tickets/1";

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private TicketService ticketService;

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
    ReflectionTestUtils.setField(ticket, "id", 1L);

    return ticket;
  }

  // UJI CORRELATION ID
  @Test
  void shouldGenerateCorrelationIdWhenHeaderIsMissing() throws Exception {
    when(ticketService.findById(1L)).thenReturn(Optional.of(sampleTicket()));

    mockMvc.perform(get(ENDPOINT))
        .andExpect(status().isOk())
        .andExpect(header().exists(CORRELATION_ID_HEADER))
        .andExpect(header().string(CORRELATION_ID_HEADER, not(emptyOrNullString())))
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.category.id").value(1))
        .andExpect(jsonPath("$.category.name").value("BILLING"));
  }

  @Test
  void shouldPropagateExistingCorrelationIdFromRequest() throws Exception {
    String existingId = "corr-2026-abc-123";
    when(ticketService.findById(1L)).thenReturn(Optional.of(sampleTicket()));

    mockMvc.perform(get(ENDPOINT)
        .header(CORRELATION_ID_HEADER, existingId))
        .andExpect(status().isOk())
        .andExpect(header().string(CORRELATION_ID_HEADER, existingId));
  }

  // UJI CORS
  @Test
  void shouldAllowCorsPreflightRequestFromAllowedOrigin() throws Exception {
    mockMvc.perform(options(ENDPOINT)
        .header("Origin", ALLOWED_ORIGIN)
        .header("Access-Control-Request-Method", "GET")
        .header("Access-Control-Request-Headers", CORRELATION_ID_HEADER))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", ALLOWED_ORIGIN))
        .andExpect(header().string("Access-Control-Allow-Methods", containsString("GET")));
  }

  @Test
  void shouldIncludeCorsHeadersOnActualGetRequest() throws Exception {
    when(ticketService.findById(1L)).thenReturn(Optional.of(sampleTicket()));

    mockMvc.perform(get(ENDPOINT)
        .header("Origin", ALLOWED_ORIGIN))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", ALLOWED_ORIGIN));
  }

  @Test
  void shouldRejectRequestFromDisallowedOrigin() throws Exception {
    mockMvc.perform(get(ENDPOINT)
        .header("Origin", "https://untrusted-origin.example.com"))
        .andExpect(status().isForbidden());
  }
}