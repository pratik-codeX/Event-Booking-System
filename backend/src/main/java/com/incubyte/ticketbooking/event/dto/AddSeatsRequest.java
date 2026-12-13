package com.incubyte.ticketbooking.event.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddSeatsRequest(
        @NotNull(message = "Seats count is required")
        @Min(value = 1, message = "Number of seats must be greater than zero")
        Integer seats
) {
}
