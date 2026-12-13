package com.incubyte.ticketbooking.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.incubyte.ticketbooking.booking.dto.BookingResponse;
import com.incubyte.ticketbooking.event.Event;
import com.incubyte.ticketbooking.user.Role;
import com.incubyte.ticketbooking.user.User;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CancellationServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private SeatAvailabilityService seatAvailabilityService;

    @InjectMocks
    private CancellationService cancellationService;

    @Test
    void shouldCancelOwnedConfirmedBookingAndRestoreSeatsOnce() {
        Booking booking = createBooking(100L, 1L, 10L, 3, LocalDateTime.now().plusDays(2), BookingStatus.CONFIRMED);

        when(bookingRepository.findByIdWithEventAndUser(100L)).thenReturn(Optional.of(booking));
        when(bookingRepository.markCancelledIfConfirmed(100L, 1L)).thenReturn(1);

        BookingResponse response = cancellationService.cancelBooking(100L, 1L);

        assertEquals(BookingStatus.CANCELLED, response.status());
        verify(bookingRepository).markCancelledIfConfirmed(100L, 1L);
        verify(seatAvailabilityService).restoreSeats(10L, 3);
    }

    @Test
    void shouldRejectCancellationWhenBookingDoesNotExist() {
        when(bookingRepository.findByIdWithEventAndUser(999L)).thenReturn(Optional.empty());

        assertThrows(BookingNotFoundException.class,
                () -> cancellationService.cancelBooking(999L, 1L));

        verifyNoInteractions(seatAvailabilityService);
    }

    @Test
    void shouldRejectCancellationByAnotherUser() {
        Booking booking = createBooking(100L, 1L, 10L, 2, LocalDateTime.now().plusDays(2), BookingStatus.CONFIRMED);
        when(bookingRepository.findByIdWithEventAndUser(100L)).thenReturn(Optional.of(booking));

        assertThrows(UnauthorizedBookingAccessException.class,
                () -> cancellationService.cancelBooking(100L, 2L));

        verifyNoInteractions(seatAvailabilityService);
    }

    @Test
    void shouldRejectCancellationAfterEventHasStarted() {
        Booking booking = createBooking(100L, 1L, 10L, 2, LocalDateTime.now().minusMinutes(10), BookingStatus.CONFIRMED);
        when(bookingRepository.findByIdWithEventAndUser(100L)).thenReturn(Optional.of(booking));

        assertThrows(EventAlreadyStartedException.class,
                () -> cancellationService.cancelBooking(100L, 1L));

        verifyNoInteractions(seatAvailabilityService);
    }

    @Test
    void shouldRejectSecondCancellationWhenAlreadyCancelled() {
        Booking booking = createBooking(100L, 1L, 10L, 2, LocalDateTime.now().plusDays(2), BookingStatus.CANCELLED);
        when(bookingRepository.findByIdWithEventAndUser(100L)).thenReturn(Optional.of(booking));

        assertThrows(BookingAlreadyCancelledException.class,
                () -> cancellationService.cancelBooking(100L, 1L));

        verifyNoInteractions(seatAvailabilityService);
    }

    @Test
    void shouldRejectConcurrentDoubleCancellationAndNotRestoreSeatsTwice() {
        Booking booking = createBooking(100L, 1L, 10L, 2, LocalDateTime.now().plusDays(2), BookingStatus.CONFIRMED);
        when(bookingRepository.findByIdWithEventAndUser(100L)).thenReturn(Optional.of(booking));
        when(bookingRepository.markCancelledIfConfirmed(100L, 1L)).thenReturn(0);

        assertThrows(BookingAlreadyCancelledException.class,
                () -> cancellationService.cancelBooking(100L, 1L));

        verifyNoInteractions(seatAvailabilityService);
    }

    private Booking createBooking(
            Long bookingId,
            Long userId,
            Long eventId,
            int tickets,
            LocalDateTime eventDateTime,
            BookingStatus status) {
        User user = new User("user" + userId + "@example.com", "hashed", Role.USER);
        ReflectionTestUtils.setField(user, "id", userId);

        Event event = new Event("EVT-" + eventId, "Concert", "Mumbai", "MUSIC", eventDateTime, new BigDecimal("400.00"), 10);
        ReflectionTestUtils.setField(event, "id", eventId);

        Booking booking = new Booking(
                user,
                event,
                tickets,
                new BigDecimal("400.00"),
                new BigDecimal("400.00").multiply(BigDecimal.valueOf(tickets)),
                LocalDateTime.now().minusHours(1),
                status
        );
        ReflectionTestUtils.setField(booking, "id", bookingId);
        return booking;
    }
}
