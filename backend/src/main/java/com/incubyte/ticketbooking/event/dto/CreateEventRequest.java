
package com.incubyte.ticketbooking.event.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateEventRequest(

    @NotBlank(message = "Event code is required")
    String eventCode,

    @NotBlank(message = "Event name is required")
    String name,

    @NotBlank(message = "Venue is required")
    String venue,

    @NotBlank(message = "Category is required")
    String category,

    @NotNull(message = "Event date and time are required")
    LocalDateTime eventDateTime,

    @NotNull(message = "Ticket price is required")
    @Positive(message = "Ticket price must be greater than zero")
    BigDecimal ticketPrice,

    @NotNull(message = "Available seats are required")
    @Positive(message = "Available seats must be at least one")
    Integer seatsAvailable

) {}
