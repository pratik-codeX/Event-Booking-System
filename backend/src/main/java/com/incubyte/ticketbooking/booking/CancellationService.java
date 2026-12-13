package com.incubyte.ticketbooking.booking;

import com.incubyte.ticketbooking.booking.dto.BookingResponse;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CancellationService {

    private final BookingRepository bookingRepository;
    private final SeatAvailabilityService seatAvailabilityService;

    public CancellationService(
            BookingRepository bookingRepository,
            SeatAvailabilityService seatAvailabilityService) {
        this.bookingRepository = bookingRepository;
        this.seatAvailabilityService = seatAvailabilityService;
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, Long userId) {
        Booking booking = bookingRepository.findByIdWithEventAndUser(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Booking not found with id: " + bookingId));

        if (!booking.getUser().getId().equals(userId)) {
            throw new UnauthorizedBookingAccessException("You are not authorized to cancel this booking");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingAlreadyCancelledException("Booking has already been cancelled");
        }

        if (!booking.getEvent().getEventDateTime().isAfter(LocalDateTime.now())) {
            throw new EventAlreadyStartedException("Cannot cancel booking after the event has started");
        }

        int updatedRows = bookingRepository.markCancelledIfConfirmed(bookingId, userId);
        if (updatedRows == 0) {
            throw new BookingAlreadyCancelledException("Booking has already been cancelled");
        }

        seatAvailabilityService.restoreSeats(booking.getEvent().getId(), booking.getTicketCount());
        booking.markCancelled();

        return BookingResponse.from(booking);
    }
}
