package com.incubyte.ticketbooking.booking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BookTicketRequest(
        @NotNull(message = "Ticket count is required")
        @Min(value = 1, message = "Ticket count must be at least 1")
        Integer tickets
) {
}
