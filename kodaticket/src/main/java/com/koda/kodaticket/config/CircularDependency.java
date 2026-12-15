package com.koda.kodaticket.config;

import org.springframework.context.annotation.Bean;

public class CircularDependency {
  public record TicketDemo(FileDemo file) {

  }

  public record FileDemo(TicketDemo ticket) {

  }

  @Bean
  public TicketDemo ticketDemo(FileDemo fileDemo) {
    return new TicketDemo(fileDemo);
  }

  public FileDemo fileDemo(TicketDemo ticketDemo) {
    return new FileDemo(ticketDemo);
  }
}
