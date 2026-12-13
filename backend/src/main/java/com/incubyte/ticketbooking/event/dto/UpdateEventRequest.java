package com.incubyte.ticketbooking.event.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record UpdateEventRequest(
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
        @Min(value = 0, message = "Available seats cannot be negative")
        Integer seatsAvailable
) {
}
