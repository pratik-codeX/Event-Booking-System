package com.incubyte.ticketbooking.booking.dto;

import com.incubyte.ticketbooking.booking.Booking;
import com.incubyte.ticketbooking.booking.BookingStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingResponse(
        Long bookingId,
        Long eventId,
        String eventCode,
        String eventName,
        String venue,
        LocalDateTime eventDateTime,
        Integer ticketCount,
        BigDecimal ticketPriceAtBooking,
        BigDecimal totalPrice,
        LocalDateTime bookedAt,
        BookingStatus status
) {
    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getEvent().getId(),
                booking.getEvent().getEventCode(),
                booking.getEvent().getName(),
                booking.getEvent().getVenue(),
                booking.getEvent().getEventDateTime(),
                booking.getTicketCount(),
                booking.getTicketPriceAtBooking(),
                booking.getTotalPrice(),
                booking.getBookedAt(),
                booking.getStatus()
        );
    }
}
